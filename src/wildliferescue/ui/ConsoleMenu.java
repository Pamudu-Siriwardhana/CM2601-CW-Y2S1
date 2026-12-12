package wildliferescue.ui;

import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.IncidentNotFoundException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidStatusTransitionException;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.exception.RescueException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.ReportType;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamMember;
import wildliferescue.model.TeamStatus;
import wildliferescue.model.UserRole;
import wildliferescue.service.RescueCoordinator;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConsoleMenu {

    private static final String LINE = "-".repeat(110);

    private static final String LIST = "[;,]";

    private final RescueCoordinator coordinator;
    private final InputHelper input;

    public ConsoleMenu(RescueCoordinator coordinator, InputHelper input) {
        this.coordinator = coordinator;
        this.input = input;
    }

    public void start() {
        System.out.println("==============================================");
        System.out.println("  URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("==============================================");
        loadData();
        boolean running = true;
        while (running) {
            System.out.println("\n===== MAIN MENU =====");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Coordinator");
            System.out.println("3. Rescue Team");
            System.out.println("0. Save and exit");
            int choice = input.readInt("Choose an option: ", 0, 3);
            if (choice == 1) {
                reporterMenu();
            } else if (choice == 2) {
                coordinatorMenu();
            } else if (choice == 3) {
                rescueTeamMenu();
            } else {
                running = false;
            }
        }
        saveAllWithRetry();
        System.out.println("Goodbye!");
    }

    private void reporterMenu() {
        while (true) {
            System.out.println("\n----- REPORTER -----");
            System.out.println("1. Report an incident");
            System.out.println("2. Check my incident");
            System.out.println("0. Back");
            int choice = input.readInt("Choose an option: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    reportIncident(UserRole.REPORTER);
                } else {
                    checkMyIncident();
                }
            } catch (RescueException e) {
                showError(e);
            }
        }
    }

    private void reportIncident(UserRole role) {
        System.out.println("\n--- Report Incident ---");
        if (role == UserRole.RESCUE_COORDINATOR) {
            System.out.println("(Recording a phone call: enter the caller's details as the contact details.)");
        }
        Reporter reporter = readReporter();
        AnimalType type = input.readValid("Animal type (Bird/Mammal/Reptile/Amphibian): ", AnimalType::fromText);
        AnimalCondition condition = input.readValid("Condition (Injured/Trapped/Abandoned/Displaced): ",
                AnimalCondition::fromText);
        int count = input.readInt("Number of animals: ", 1, 1000);
        String location = input.readValid("Location (street / area / landmark): ", text -> {
            if (text.isEmpty()) {
                throw new MissingLocationException();
            }
            return text;
        });
        RiskLevel risk = input.readValid("Location risk (High = road/rooftop/water, Medium, Low): ",
                RiskLevel::fromText);
        boolean danger = input.readYesNo("Is the animal in immediate danger?");
        Set<Equipment> requirements = Equipment.parseList(
                input.readLine("Special requirements, e.g. ladder;animal carrier (Enter for none): "), LIST);

        if (!input.readYesNo("Submit this report?")) {
            System.out.println("Report cancelled. No incident was created.");
            return;
        }
        RescueIncident incident = coordinator.reportIncident(new Animal(type, condition, count), location, risk,
                danger, requirements, reporter);
        if (coordinator.getLastFileError().isEmpty()) {
            System.out.println("\nIncident saved.");
        } else {
            System.out.println("\n  File error: " + coordinator.getLastFileError());
        }
        System.out.println("  Incident ID : " + incident.getIncidentId() + "   (keep this ID to check your report)");
        System.out.println("  Priority    : " + incident.getCategory() + " (score " + incident.getPriorityScore() + ")");
        System.out.println("  Status      : " + incident.getStatus());
    }

    private Reporter readReporter() {
        while (true) {
            String name = input.readLine("Reporter name: ");
            String contact = input.readLine("Contact phone or email: ");
            try {
                return new Reporter(name, contact);
            } catch (InvalidInputException e) {
                showError(e);
            }
        }
    }

    private void checkMyIncident() {
        String contact = input.readLine("Contact details you used in the report: ");
        viewOneIncident(UserRole.REPORTER, contact);
    }

    private void coordinatorMenu() {
        while (true) {
            System.out.println("\n----- RESCUE COORDINATOR -----");
            System.out.println(" 1. Report an incident (phone call)");
            System.out.println(" 2. View incidents");
            System.out.println(" 3. Re-assess incident priority");
            System.out.println(" 4. Register / update a rescue team");
            System.out.println(" 5. View rescue teams");
            System.out.println(" 6. Search available teams");
            System.out.println(" 7. Assign a rescue team (highest priority first)");
            System.out.println(" 8. Update incident status");
            System.out.println(" 9. Generate rescue report");
            System.out.println("10. Load / save data");
            System.out.println(" 0. Back");
            int choice = input.readInt("Choose an option: ", 0, 10);
            if (choice == 0) {
                return;
            }
            try {
                handleCoordinatorChoice(choice);
            } catch (RescueException e) {
                showError(e);
            }
        }
    }

    private void handleCoordinatorChoice(int choice) {
        switch (choice) {
            case 1:
                reportIncident(UserRole.RESCUE_COORDINATOR);
                break;
            case 2:
                viewIncidents();
                break;
            case 3:
                reassessPriority();
                break;
            case 4:
                registerTeam();
                break;
            case 5:
                printTeams();
                break;
            case 6:
                searchTeams();
                break;
            case 7:
                assignTeam();
                break;
            case 8:
                updateStatus(UserRole.RESCUE_COORDINATOR, "");
                break;
            case 9:
                generateReport();
                break;
            default:
                loadSaveData();
        }
    }

    private void viewIncidents() {
        System.out.println("1. All incidents (by priority)  2. Filter by status  3. Filter by priority  4. One incident");
        int option = input.readInt("Choose: ", 1, 4);
        if (option == 1) {
            printIncidents(coordinator.getIncidentManager().getAllByPriority());
        } else if (option == 2) {
            IncidentStatus status = input.readValid("Status (Pending Assignment/Assigned/In Progress/Completed/"
                    + "Cancelled): ", IncidentStatus::fromText);
            printIncidents(coordinator.getIncidentManager().filterByStatus(status));
        } else if (option == 3) {
            PriorityCategory category = input.readValid("Priority (Critical/High/Medium/Low): ",
                    PriorityCategory::fromText);
            printIncidents(coordinator.getIncidentManager().filterByCategory(category));
        } else {
            viewOneIncident(UserRole.RESCUE_COORDINATOR, "");
        }
    }

    private void reassessPriority() {
        String id = input.readLine("Incident ID: ");
        RescueIncident incident = coordinator.getIncidentManager().findIncident(id);
        System.out.println("Current: danger = " + incident.isImmediateDanger() + ", risk = " + incident.getRiskLevel()
                + ", priority = " + incident.getCategory() + " (" + incident.getPriorityScore() + ")");
        boolean danger = input.readYesNo("Is the animal in immediate danger now?");
        RiskLevel risk = input.readValid("Location risk now (High/Medium/Low): ", RiskLevel::fromText);
        incident = coordinator.reassessPriority(id, danger, risk);
        System.out.println("New priority: " + incident.getCategory() + " (score " + incident.getPriorityScore() + ")");
    }

    private void registerTeam() {
        System.out.println("1. Register a new team   2. Update an existing team");
        if (input.readInt("Choose: ", 1, 2) == 2) {
            updateTeam();
            return;
        }
        while (true) {
            System.out.println("\n--- Register Rescue Team ---");
            try {
                RescueTeam team = readNewTeam();
                coordinator.registerTeam(team);
                System.out.println("Team " + team.getTeamId() + " registered.");
                return;
            } catch (FileOperationException e) {
                showError(e);
                return;
            } catch (RescueException e) {
                showError(e);
                if (!input.readYesNo("Enter the team details again?")) {
                    return;
                }
            }
        }
    }

    private RescueTeam readNewTeam() {
        String teamId = input.readLine("Team ID (e.g. TEAM-07): ");
        String name = input.readLine("Team name: ");
        List<TeamMember> members = new ArrayList<>();
        while (true) {
            String memberName = input.readLine("Member name (Enter to finish): ");
            if (memberName.isEmpty()) {
                break;
            }
            members.add(new TeamMember(memberName, input.readLine("Position (e.g. Team Lead): ")));
        }
        Set<AnimalType> types = input.readValid("Animal categories, e.g. Bird;Mammal: ", this::parseAnimalTypes);
        Set<String> skills = readSkills();
        Set<Equipment> equipment = Equipment.parseList(input.readLine("Equipment, e.g. ladder;net: "), LIST);
        TeamStatus status = readTeamStatus();
        int max = input.readInt("Maximum simultaneous incidents: ", 1, 20);
        return new RescueTeam(teamId, name, members, types, skills, equipment, status, max);
    }

    private void updateTeam() {
        RescueTeam team = coordinator.findTeam(input.readLine("Team ID to update: "));
        System.out.println("Current: " + team);
        System.out.println("Skills : " + team.getSkills());
        String skillText = input.readLine("New skills (Enter to keep): ");
        String equipmentText = input.readLine("New equipment (Enter to keep): ");
        Set<String> skills = skillText.isEmpty() ? team.getSkills()
                : new LinkedHashSet<>(Arrays.asList(skillText.split(LIST)));
        Set<Equipment> equipment = equipmentText.isEmpty() ? team.getEquipment()
                : Equipment.parseList(equipmentText, LIST);
        TeamStatus status = readTeamStatus();
        RescueTeam edited = new RescueTeam(team.getTeamId(), team.getName(), team.getMembers(),
                team.getAnimalTypes(), skills, equipment, status, team.getMaxIncidents());
        coordinator.updateTeam(edited);
        System.out.println("Team " + edited.getTeamId() + " updated.");
    }

    private Set<String> readSkills() {
        String text = input.readLine("Rescue skills, e.g. bird handling;first aid;extraction: ");
        return new LinkedHashSet<>(Arrays.asList(text.split(LIST)));
    }

    private TeamStatus readTeamStatus() {
        return input.readValid("Status (Available/Unavailable): ", text -> {
            TeamStatus status = TeamStatus.fromText(text);
            if (status == TeamStatus.ASSIGNED) {
                throw new InvalidTeamException("choose Available or Unavailable");
            }
            return status;
        });
    }

    private Set<AnimalType> parseAnimalTypes(String text) {
        Set<AnimalType> types = new LinkedHashSet<>();
        for (String part : text.split(LIST)) {
            if (!part.trim().isEmpty()) {
                types.add(AnimalType.fromText(part));
            }
        }
        if (types.isEmpty()) {
            throw new InvalidTeamException("at least one animal category is required");
        }
        return types;
    }

    private void searchTeams() {
        List<RescueIncident> pending = coordinator.getIncidentManager().getPendingQueue();
        printIncidents(pending);
        if (pending.isEmpty()) {
            return;
        }
        String text = input.readLine("Pending incident ID(s), separate several with ; : ");
        List<String> ids = new ArrayList<>();
        for (String id : text.split(LIST)) {
            if (!id.trim().isEmpty()) {
                ids.add(id.trim());
            }
        }
        if (ids.size() == 1) {
            printTeamResult(ids.get(0), coordinator.searchAvailableTeams(ids.get(0)));
        } else if (ids.size() > 1) {
            System.out.println("Searching " + ids.size() + " incidents concurrently...");
            for (Map.Entry<String, List<RescueTeam>> result : coordinator.searchAvailableTeams(ids).entrySet()) {
                printTeamResult(result.getKey(), result.getValue());
            }
        }
    }

    private void printTeamResult(String incidentId, List<RescueTeam> teams) {
        System.out.println("\nSuitable teams for " + incidentId.toUpperCase() + ":");
        if (teams.isEmpty()) {
            System.out.println("  No suitable team available. The incident stays in Pending Assignment.");
        }
        int rank = 1;
        for (RescueTeam team : teams) {
            System.out.println("  " + rank++ + ". " + team);
        }
    }

    private void assignTeam() {
        RescueIncident incident = coordinator.getHighestPriorityPending();
        System.out.println("Highest-priority pending incident:\n  " + incident);
        String otherId = input.readLine("Press Enter to assign it, or type another pending incident ID: ");
        if (!otherId.isEmpty()) {
            incident = coordinator.getIncidentManager().findIncident(otherId);
        }
        List<RescueTeam> teams = coordinator.searchAvailableTeams(incident.getIncidentId());
        printTeamResult(incident.getIncidentId(), teams);
        if (teams.isEmpty()) {
            return;
        }
        while (true) {
            String teamId = input.readLine("Team ID to assign (Enter to cancel): ");
            if (teamId.isEmpty()) {
                System.out.println("Cancelled. The incident stays in Pending Assignment.");
                return;
            }
            try {
                coordinator.assignTeam(incident.getIncidentId(), teamId);
                System.out.println(incident.getIncidentId() + " assigned to " + teamId.toUpperCase() + ".");
                notifyTeam(incident);
                return;
            } catch (FileOperationException e) {
                System.out.println("  File error: the assignment was rolled back. (" + e.getMessage() + ")");
                return;
            } catch (TeamUnavailableException | MissingEquipmentException
                     | InvalidTeamException e) {
                showError(e);
            }
        }
    }

    private void notifyTeam(RescueIncident incident) {
        System.out.println("\n>>> NOTIFICATION TO " + incident.getAssignedTeamId() + ": new rescue assignment");
        printDetails(incident);
    }

    private void generateReport() {
        String report = null;
        while (report == null) {
            ReportType type = input.readValid("Report type (Completed/Pending/Both): ", ReportType::fromText);
            LocalDate from = input.readOptionalDate("From date yyyy-mm-dd (Enter for none): ");
            LocalDate to = input.readOptionalDate("To date yyyy-mm-dd (Enter for none): ");
            try {
                report = coordinator.generateReport(type, from, to);
            } catch (InvalidInputException e) {
                showError(e);
            }
        }
        System.out.println(report);
        try {
            Path file = coordinator.saveReport(report);
            System.out.println("Report saved to " + file.toAbsolutePath());
        } catch (FileOperationException e) {
            System.out.println("The report could not be saved; it is shown on screen only. (" + e.getMessage() + ")");
        }
    }

    private void loadSaveData() {
        System.out.println("1. Reload data from the CSV files   2. Save all data");
        if (input.readInt("Choose: ", 1, 2) == 2) {
            saveAllWithRetry();
            return;
        }
        if (input.readYesNo("Unsaved changes in memory will be replaced. Continue?")) {
            loadData();
        }
    }

    private void rescueTeamMenu() {
        RescueTeam team;
        try {
            team = coordinator.findTeam(input.readLine("Your team ID: "));
        } catch (InvalidTeamException e) {
            showError(e);
            return;
        }
        while (true) {
            System.out.println("\n----- RESCUE TEAM " + team.getTeamId() + " (" + team.getName() + ") -----");
            System.out.println("1. View my assigned incidents");
            System.out.println("2. View one incident");
            System.out.println("3. Update incident status");
            System.out.println("0. Back");
            int choice = input.readInt("Choose an option: ", 0, 3);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    printIncidents(coordinator.getIncidentManager().getIncidentsForTeam(team.getTeamId()));
                } else if (choice == 2) {
                    viewOneIncident(UserRole.RESCUE_TEAM, team.getTeamId());
                } else {
                    updateStatus(UserRole.RESCUE_TEAM, team.getTeamId());
                }
            } catch (RescueException e) {
                showError(e);
            }
        }
    }

    private void loadData() {
        try {
            System.out.println(coordinator.loadData());
        } catch (FileOperationException e) {
            showError(e);
            System.out.println("  Starting with empty data.");
        }
        for (String rejected : coordinator.getRejectedLines()) {
            System.out.println("  Rejected: " + rejected);
        }
    }

    private void saveAllWithRetry() {
        while (true) {
            try {
                coordinator.saveAll();
                System.out.println("All data saved.");
                return;
            } catch (FileOperationException e) {
                showError(e);
                if (!input.readYesNo("Retry saving?")) {
                    return;
                }
            }
        }
    }

    private void viewOneIncident(UserRole role, String userKey) {
        while (true) {
            String id = input.readLine("Incident ID (Enter to cancel): ");
            if (id.isEmpty()) {
                return;
            }
            try {
                printDetails(coordinator.getIncidentManager().viewIncident(id, role, userKey));
                return;
            } catch (IncidentNotFoundException e) {
                showError(e);
            }
        }
    }

    private void updateStatus(UserRole role, String teamId) {
        String id = input.readLine("Incident ID: ");
        RescueIncident incident = coordinator.getIncidentManager().viewIncident(id, role, teamId);
        List<IncidentStatus> allowed = allowedStatuses(incident, role);
        if (allowed.isEmpty()) {
            System.out.println(incident.getIncidentId() + " is " + incident.getStatus() + " and cannot be changed.");
            return;
        }
        while (true) {
            System.out.println("Current status: " + incident.getStatus() + "   Allowed next: " + allowed);
            String text = input.readLine("New status (Enter to cancel): ");
            if (text.isEmpty()) {
                System.out.println("Cancelled. The status was not changed.");
                return;
            }
            try {
                IncidentStatus next = IncidentStatus.fromText(text);
                String notes = input.readLine("Notes: ");
                coordinator.updateIncidentStatus(id, next, notes, role, teamId);
                System.out.println(incident.getIncidentId() + " is now " + incident.getStatus() + ".");
                return;
            } catch (InvalidStatusTransitionException | InvalidInputException e) {
                showError(e);
            }
        }
    }

    private List<IncidentStatus> allowedStatuses(RescueIncident incident, UserRole role) {
        List<IncidentStatus> allowed = new ArrayList<>();
        for (IncidentStatus status : IncidentStatus.values()) {
            boolean hidden = status == IncidentStatus.ASSIGNED
                    || (status == IncidentStatus.PENDING_ASSIGNMENT && role == UserRole.RESCUE_TEAM);
            if (!hidden && incident.getStatus().canMoveTo(status)) {
                allowed.add(status);
            }
        }
        return allowed;
    }

    private void printIncidents(List<RescueIncident> incidents) {
        System.out.println(LINE);
        System.out.printf("%-8s %-9s %3s  %-18s %-28s %-22s %s%n", "ID", "PRIORITY", "PTS", "STATUS", "ANIMAL",
                "LOCATION", "TEAM");
        System.out.println(LINE);
        if (incidents.isEmpty()) {
            System.out.println("(no incidents)");
        }
        for (RescueIncident incident : incidents) {
            System.out.println(incident);
        }
    }

    private void printTeams() {
        System.out.println(LINE);
        for (RescueTeam team : coordinator.getTeams()) {
            System.out.println(team);
        }
    }

    private void printDetails(RescueIncident i) {
        System.out.println(LINE);
        System.out.println("Incident     : " + i.getIncidentId());
        System.out.println("Animal       : " + i.getAnimal());
        System.out.println("Location     : " + i.getLocation() + " (risk " + i.getRiskLevel() + ")");
        System.out.println("Danger       : " + (i.isImmediateDanger() ? "Yes" : "No"));
        System.out.println("Requirements : " + (i.getRequirements().isEmpty() ? "none" : i.getRequirements()));
        System.out.println("Priority     : " + i.getCategory() + " (score " + i.getPriorityScore() + ")"
                + (i.isPriorityInvalid() ? "  PRIORITY INVALID" : "") + (i.isNeedsReview() ? "  NEEDS REVIEW" : ""));
        System.out.println("Status       : " + i.getStatus());
        System.out.println("Team         : " + (i.getAssignedTeamId().isEmpty() ? "-" : i.getAssignedTeamId()));
        System.out.println("Reported     : " + i.getReportedAt() + " by " + i.getReporter().getName());
        System.out.println("Notes        : " + (i.getNotes().isEmpty() ? "-" : String.join(" | ", i.getNotes())));
        System.out.println(LINE);
    }

    private void showError(RescueException e) {
        if (e instanceof FileOperationException) {
            System.out.println("  File error: " + e.getMessage());
        } else {
            System.out.println("  Error: " + e.getMessage());
        }
    }
}
