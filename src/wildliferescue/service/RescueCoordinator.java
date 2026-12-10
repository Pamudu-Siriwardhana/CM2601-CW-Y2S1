package wildliferescue.service;

import wildliferescue.exception.AccessDeniedException;
import wildliferescue.exception.DuplicateIncidentException;
import wildliferescue.exception.DuplicateTeamException;
import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.file.FileManager;
import wildliferescue.model.Animal;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.ReportType;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.UserRole;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RescueCoordinator {

    private final FileManager fileManager;
    private final IncidentManager incidentManager;
    private final TeamMatcher teamMatcher;
    private final Map<String, RescueTeam> teams = new LinkedHashMap<>();
    private String lastFileError = "";

    public RescueCoordinator(FileManager fileManager) {
        this.fileManager = fileManager;
        this.incidentManager = new IncidentManager(new PriorityCalculator());
        this.teamMatcher = new TeamMatcher();
    }

    public String loadData() {
        incidentManager.clear();
        teams.clear();
        fileManager.clearRejectedLines();
        int duplicates = 0;
        for (RescueTeam team : fileManager.loadTeams()) {
            if (teams.putIfAbsent(team.getTeamId(), team) != null) {
                fileManager.logError("Skipped duplicate team ID " + team.getTeamId());
                duplicates++;
            }
        }
        for (RescueIncident incident : fileManager.loadIncidents()) {
            try {
                incidentManager.addIncident(incident);
            } catch (DuplicateIncidentException e) {
                fileManager.logError("Skipped " + e.getMessage());
                duplicates++;
            }
        }
        restoreWorkloads();
        int rejected = fileManager.getRejectedLines().size() + duplicates;
        return "Loaded " + incidentManager.getAll().size() + " incident(s) and " + teams.size()
                + " team(s). Rejected " + rejected + " record(s).";
    }

    private void restoreWorkloads() {
        for (RescueTeam team : teams.values()) {
            team.restoreWorkload(incidentManager.getIncidentsForTeam(team.getTeamId()).size());
        }
    }

    public List<String> getRejectedLines() {
        return fileManager.getRejectedLines();
    }

    public void saveAll() {
        fileManager.saveIncidents(incidentManager.getAll());
        fileManager.saveTeams(teams.values());
    }

    public RescueIncident reportIncident(Animal animal, String location, RiskLevel riskLevel, boolean immediateDanger,
                                         Set<Equipment> requirements, Reporter reporter) {
        lastFileError = "";
        RescueIncident incident = incidentManager.reportIncident(animal, location, riskLevel, immediateDanger,
                requirements, reporter);
        try {
            fileManager.saveIncidents(incidentManager.getAll());
        } catch (FileOperationException e) {
            lastFileError = e.getMessage();
        }
        return incident;
    }

    public String getLastFileError() {
        return lastFileError;
    }

    public RescueIncident reassessPriority(String incidentId, boolean immediateDanger, RiskLevel riskLevel) {
        RescueIncident incident = incidentManager.reassessPriority(incidentId, immediateDanger, riskLevel);
        saveAll();
        return incident;
    }

    public void updateIncidentStatus(String incidentId, IncidentStatus next, String notes, UserRole role,
                                     String teamId) {
        RescueIncident incident = incidentManager.findIncident(incidentId);
        if (role == UserRole.RESCUE_TEAM && !incident.getAssignedTeamId().equalsIgnoreCase(teamId)) {
            throw new AccessDeniedException(incidentId + " is not assigned to your team.");
        }
        if (role == UserRole.REPORTER) {
            throw new AccessDeniedException("reporters cannot change an incident.");
        }
        if (next == IncidentStatus.PENDING_ASSIGNMENT && role != UserRole.RESCUE_COORDINATOR) {
            throw new AccessDeniedException("only the rescue coordinator can return an incident to pending.");
        }
        if (next == IncidentStatus.ASSIGNED) {
            throw new InvalidInputException("Use 'Assign rescue team' to assign an incident.");
        }
        String previousTeam = incident.getAssignedTeamId();
        incident.changeStatus(next);
        incident.addNote(notes == null || notes.trim().isEmpty() ? next.toString() : next + ": " + notes);
        boolean releasesTeam = next == IncidentStatus.COMPLETED || next == IncidentStatus.CANCELLED
                || next == IncidentStatus.PENDING_ASSIGNMENT;
        if (releasesTeam && !previousTeam.isEmpty() && teams.containsKey(previousTeam)) {
            teams.get(previousTeam).releaseWorkload();
        }
        saveAll();
    }

    public void registerTeam(RescueTeam team) {
        if (teams.containsKey(team.getTeamId())) {
            throw new DuplicateTeamException(team.getTeamId());
        }
        teams.put(team.getTeamId(), team);
        fileManager.saveTeams(teams.values());
    }

    public void updateTeam(RescueTeam edited) {
        RescueTeam current = findTeam(edited.getTeamId());
        edited.restoreWorkload(current.getWorkload());
        teams.put(edited.getTeamId(), edited);
        fileManager.saveTeams(teams.values());
    }

    public RescueTeam findTeam(String teamId) {
        RescueTeam team = teamId == null ? null : teams.get(teamId.trim().toUpperCase());
        if (team == null) {
            throw new InvalidTeamException("no team with ID '" + teamId + "'");
        }
        return team;
    }

    public Collection<RescueTeam> getTeams() {
        return teams.values();
    }

    public List<RescueTeam> searchAvailableTeams(String incidentId) {
        RescueIncident incident = findPendingIncident(incidentId);
        return teamMatcher.findSuitableTeams(incident, teams.values());
    }

    public Map<String, List<RescueTeam>> searchAvailableTeams(List<String> incidentIds) {
        List<RescueIncident> selected = new ArrayList<>();
        for (String id : incidentIds) {
            selected.add(findPendingIncident(id));
        }
        return teamMatcher.searchConcurrently(selected, teams.values());
    }

    private RescueIncident findPendingIncident(String incidentId) {
        RescueIncident incident = incidentManager.findIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new InvalidInputException(incident.getIncidentId() + " is " + incident.getStatus()
                    + "; only Pending Assignment incidents can be searched.");
        }
        return incident;
    }

    public RescueIncident getHighestPriorityPending() {
        List<RescueIncident> queue = incidentManager.getPendingQueue();
        if (queue.isEmpty()) {
            throw new InvalidInputException("No incidents are waiting for assignment.");
        }
        return queue.get(0);
    }

    public synchronized void assignTeam(String incidentId, String teamId) {
        RescueIncident incident = incidentManager.findIncident(incidentId);
        RescueTeam team = findTeam(teamId);
        teamMatcher.checkAssignment(team, incident);
        team.addWorkload();
        incident.assignTeam(team.getTeamId());
        incident.addNote("Assigned to " + team.getTeamId());
        try {
            saveAll();
        } catch (FileOperationException e) {
            incident.undoAssignment();
            team.releaseWorkload();
            incident.addNote("Assignment to " + team.getTeamId() + " rolled back (file error)");
            undoSavedAssignment();
            throw e;
        }
    }

    private void undoSavedAssignment() {
        try {
            fileManager.saveIncidents(incidentManager.getAll());
        } catch (FileOperationException e) {
            fileManager.logError("The rolled back assignment could not be removed from incidents.csv");
        }
    }

    public String generateReport(ReportType type, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidInputException("Invalid date range: the start date is after the end date.");
        }
        loadLatestData();
        List<RescueIncident> selected = new ArrayList<>();
        for (RescueIncident incident : incidentManager.getAllByPriority()) {
            boolean completed = incident.getStatus() == IncidentStatus.COMPLETED;
            // "pending" means not finished yet: Pending Assignment, Assigned or In Progress
            boolean pending = !completed && incident.getStatus() != IncidentStatus.CANCELLED;
            boolean typeMatches = (completed && type != ReportType.PENDING)
                    || (pending && type != ReportType.COMPLETED);
            LocalDate day = incident.getReportedAt().toLocalDate();
            boolean inRange = (from == null || !day.isBefore(from)) && (to == null || !day.isAfter(to));
            if (typeMatches && inRange) {
                selected.add(incident);
            }
        }

        Map<IncidentStatus, Integer> byStatus = new HashMap<>();
        Map<PriorityCategory, Integer> byPriority = new HashMap<>();
        for (RescueIncident incident : selected) {
            byStatus.merge(incident.getStatus(), 1, Integer::sum);
            byPriority.merge(incident.getCategory(), 1, Integer::sum);
        }

        StringBuilder report = new StringBuilder();
        report.append("==================== RESCUE REPORT ====================\n");
        report.append("Generated : ").append(LocalDateTime.now().withNano(0)).append('\n');
        report.append("Type      : ").append(type).append('\n');
        report.append("Dates     : ").append(from == null ? "any" : from).append(" to ")
                .append(to == null ? "any" : to).append('\n');
        report.append("Total incidents: ").append(selected.size()).append("\n\nBy status:\n");
        for (IncidentStatus status : IncidentStatus.values()) {
            report.append(String.format("  %-20s %d%n", status, byStatus.getOrDefault(status, 0)));
        }
        report.append("By priority:\n");
        for (PriorityCategory category : PriorityCategory.values()) {
            report.append(String.format("  %-20s %d%n", category, byPriority.getOrDefault(category, 0)));
        }
        report.append("\nIncidents:\n");
        if (selected.isEmpty()) {
            report.append("  (none)\n");
        }
        for (RescueIncident incident : selected) {
            report.append("  ").append(incident).append('\n');
        }
        report.append("=======================================================");
        return report.toString();
    }

    private void loadLatestData() {
        try {
            saveAll();
            loadData();
        } catch (FileOperationException e) {
            fileManager.logError("The report uses the data in memory: " + e.getMessage());
        }
    }

    public Path saveReport(String reportText) {
        return fileManager.saveReport(reportText);
    }

    public IncidentManager getIncidentManager() {
        return incidentManager;
    }

}
