package wildliferescue.file;

import wildliferescue.exception.FileOperationException;
import wildliferescue.exception.InvalidCsvDataException;
import wildliferescue.exception.RescueException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.NamedValue;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamMember;
import wildliferescue.model.TeamStatus;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FileManager {

    public static final String INCIDENT_HEADER = "incidentId,animalType,condition,count,location,riskLevel,"
            + "immediateDanger,requirements,reporterName,reporterContact,reportedAt,score,category,status,"
            + "teamId,priorityInvalid,needsReview,notes";
    public static final String TEAM_HEADER = "teamId,name,members,animalTypes,skills,equipment,status,maxIncidents";
    private static final int INCIDENT_COLUMNS = 18;
    private static final int TEAM_COLUMNS = 8;
    private static final String LIST_SEPARATOR = ";";

    private final Path incidentsFile;
    private final Path teamsFile;
    private final Path reportFolder;
    private final Path errorLog;
    private final List<String> rejectedLines = new ArrayList<>();
    private final Set<Path> unreadableFiles = new HashSet<>();

    public FileManager(Path dataFolder) {
        this.incidentsFile = dataFolder.resolve("incidents.csv");
        this.teamsFile = dataFolder.resolve("teams.csv");
        this.reportFolder = dataFolder.resolve("reports");
        this.errorLog = dataFolder.resolve("error_log.txt");
    }

    public List<RescueIncident> loadIncidents() {
        List<RescueIncident> incidents = new ArrayList<>();
        int lineNumber = 1;
        for (String line : readLines(incidentsFile)) {
            lineNumber++;
            if (line.trim().isEmpty()) {
                continue;
            }
            try {
                incidents.add(parseIncident(line, lineNumber));
            } catch (InvalidCsvDataException e) {
                reject(e.getMessage());
                logError("The skipped row was: " + line);
            }
        }
        return incidents;
    }

    public List<RescueTeam> loadTeams() {
        List<RescueTeam> teams = new ArrayList<>();
        int lineNumber = 1;
        for (String line : readLines(teamsFile)) {
            lineNumber++;
            if (line.trim().isEmpty()) {
                continue;
            }
            try {
                teams.add(parseTeam(line, lineNumber));
            } catch (InvalidCsvDataException e) {
                reject(e.getMessage());
                logError("The skipped row was: " + line);
            }
        }
        return teams;
    }

    private RescueIncident parseIncident(String line, int lineNumber) {
        String[] f = line.split(",", -1);
        if (f.length != INCIDENT_COLUMNS) {
            throw new InvalidCsvDataException("incidents.csv", lineNumber,
                    "expected " + INCIDENT_COLUMNS + " columns but found " + f.length);
        }
        try {
            boolean invalid = parseBoolean(f[15]);
            Animal animal = new Animal(AnimalType.fromText(f[1]), conditionOf(f[2], invalid),
                    Integer.parseInt(f[3].trim()));
            RescueIncident incident = new RescueIncident(f[0].trim(), animal, f[4], riskOf(f[5], invalid),
                    parseBoolean(f[6]), Equipment.parseList(f[7], LIST_SEPARATOR),
                    new Reporter(f[8], f[9]), LocalDateTime.parse(f[10].trim()));
            incident.setPriority(Integer.parseInt(f[11].trim()), PriorityCategory.fromText(f[12]));
            incident.restoreState(IncidentStatus.fromText(f[13]), f[14].trim(), invalid,
                    parseBoolean(f[16]));
            for (String note : f[17].split(LIST_SEPARATOR)) {
                incident.addNote(note);
            }
            return incident;
        } catch (RescueException | IllegalArgumentException | DateTimeParseException e) {
            throw new InvalidCsvDataException("incidents.csv", lineNumber, e.getMessage());
        }
    }

    private RescueTeam parseTeam(String line, int lineNumber) {
        String[] f = line.split(",", -1);
        if (f.length != TEAM_COLUMNS) {
            throw new InvalidCsvDataException("teams.csv", lineNumber,
                    "expected " + TEAM_COLUMNS + " columns but found " + f.length);
        }
        try {
            List<TeamMember> members = new ArrayList<>();
            for (String member : f[2].split(LIST_SEPARATOR)) {
                if (!member.trim().isEmpty()) {
                    String[] parts = member.split(":", 2);
                    members.add(new TeamMember(parts[0], parts.length > 1 ? parts[1] : ""));
                }
            }
            Set<AnimalType> animalTypes = new LinkedHashSet<>();
            for (String type : f[3].split(LIST_SEPARATOR)) {
                if (!type.trim().isEmpty()) {
                    animalTypes.add(AnimalType.fromText(type));
                }
            }
            Set<String> skills = new LinkedHashSet<>();
            for (String skill : f[4].split(LIST_SEPARATOR)) {
                if (!skill.trim().isEmpty()) {
                    skills.add(skill);
                }
            }
            return new RescueTeam(f[0], f[1], members, animalTypes, skills, Equipment.parseList(f[5], LIST_SEPARATOR),
                    TeamStatus.fromText(f[6]), Integer.parseInt(f[7].trim()));
        } catch (RescueException | IllegalArgumentException e) {
            throw new InvalidCsvDataException("teams.csv", lineNumber, e.getMessage());
        }
    }

    public void saveIncidents(Collection<RescueIncident> incidents) {
        if (incidents.isEmpty() && !Files.exists(incidentsFile)) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) {
            lines.add(String.join(",",
                    i.getIncidentId(), i.getAnimal().getType().getName(), nameOf(i.getAnimal().getCondition()),
                    String.valueOf(i.getAnimal().getCount()), clean(i.getLocation()), nameOf(i.getRiskLevel()),
                    String.valueOf(i.isImmediateDanger()), joinEquipment(i.getRequirements()),
                    clean(i.getReporter().getName()), clean(i.getReporter().getContact()),
                    i.getReportedAt().toString(), String.valueOf(i.getPriorityScore()), i.getCategory().getName(),
                    i.getStatus().getName(), i.getAssignedTeamId(), String.valueOf(i.isPriorityInvalid()),
                    String.valueOf(i.isNeedsReview()), joinTexts(i.getNotes())));
        }
        writeLines(incidentsFile, lines);
    }

    public void saveTeams(Collection<RescueTeam> teams) {
        if (teams.isEmpty() && !Files.exists(teamsFile)) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) {
            List<String> members = new ArrayList<>();
            for (TeamMember m : t.getMembers()) {
                members.add(clean(m.getName()).replace(":", " ") + ":" + clean(m.getRole()));
            }
            List<String> types = new ArrayList<>();
            for (AnimalType type : t.getAnimalTypes()) {
                types.add(type.getName());
            }
            TeamStatus status = t.getStatus() == TeamStatus.ASSIGNED ? TeamStatus.AVAILABLE : t.getStatus();
            lines.add(String.join(",", t.getTeamId(), clean(t.getName()), String.join(LIST_SEPARATOR, members),
                    String.join(LIST_SEPARATOR, types), joinTexts(t.getSkills()),
                    joinEquipment(t.getEquipment()), status.getName(), String.valueOf(t.getMaxIncidents())));
        }
        writeLines(teamsFile, lines);
    }

    public Path saveReport(String reportText) {
        String name = "rescue_report_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                + ".txt";
        Path file = reportFolder.resolve(name);
        writeLines(file, List.of(reportText));
        return file;
    }

    private List<String> readLines(Path file) {
        try {
            if (!Files.exists(file)) {
                return new ArrayList<>();
            }
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            return lines.isEmpty() ? lines : lines.subList(1, lines.size());
        } catch (IOException e) {
            unreadableFiles.add(file);
            logError("Could not read " + file + ": " + e);
            throw new FileOperationException("Could not read " + file.getFileName() + ".", e);
        }
    }

    private void writeLines(Path file, List<String> lines) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            if (unreadableFiles.contains(file)) {
                Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING);
                unreadableFiles.remove(file);
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logError("Could not write " + file + ": " + e);
            throw new FileOperationException("Could not write " + file.getFileName()
                    + ". The data is kept in memory.", e);
        }
    }

    public void logError(String message) {
        String line = LocalDateTime.now().withNano(0) + "  " + message + System.lineSeparator();
        try {
            Files.createDirectories(errorLog.toAbsolutePath().getParent());
            Files.write(errorLog, line.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Could not write to the error log: " + message);
        }
    }

    private void reject(String reason) {
        rejectedLines.add(reason);
        logError("Skipped " + reason);
    }

    public List<String> getRejectedLines() {
        return rejectedLines;
    }

    public void clearRejectedLines() {
        rejectedLines.clear();
    }

    private static boolean parseBoolean(String text) {
        String value = text.trim();
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
            throw new IllegalArgumentException("expected true or false but found '" + value + "'");
        }
        return Boolean.parseBoolean(value);
    }

    private static AnimalCondition conditionOf(String text, boolean priorityInvalid) {
        return priorityInvalid && text.trim().isEmpty() ? null : AnimalCondition.fromText(text);
    }

    private static RiskLevel riskOf(String text, boolean priorityInvalid) {
        return priorityInvalid && text.trim().isEmpty() ? null : RiskLevel.fromText(text);
    }

    private static String nameOf(NamedValue value) {
        return value == null ? "" : value.getName();
    }

    private static String clean(String text) {
        return text == null ? "" : text.replace(",", " ").replace(";", " ").replace("\n", " ").trim();
    }

    private static String joinEquipment(Set<Equipment> equipment) {
        List<String> names = new ArrayList<>();
        for (Equipment e : equipment) {
            names.add(clean(e.getName()));
        }
        return String.join(LIST_SEPARATOR, names);
    }

    private static String joinTexts(Collection<String> texts) {
        List<String> cleaned = new ArrayList<>();
        for (String text : texts) {
            cleaned.add(clean(text));
        }
        return String.join(LIST_SEPARATOR, cleaned);
    }
}