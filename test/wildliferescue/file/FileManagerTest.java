package wildliferescue.file;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wildliferescue.TestData;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileManagerTest {

    @TempDir
    Path dataFolder;

    private FileManager fileManager;

    @BeforeEach
    void setUp() {
        fileManager = new FileManager(dataFolder);
    }

    @Test
    void missingFilesMeanNoData() {
        assertTrue(fileManager.loadIncidents().isEmpty());
        assertTrue(fileManager.loadTeams().isEmpty());
        assertTrue(fileManager.getRejectedLines().isEmpty());
    }

    @Test
    void filesAreNotCreatedUntilThereIsData() {
        fileManager.saveIncidents(List.of());
        fileManager.saveTeams(List.of());
        assertFalse(Files.exists(dataFolder.resolve("incidents.csv")));
        assertFalse(Files.exists(dataFolder.resolve("teams.csv")));
    }

    @Test
    void firstSaveCreatesTheFileWithAHeaderRow() throws IOException {
        fileManager.saveIncidents(List.of(TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, "")));

        List<String> lines = Files.readAllLines(dataFolder.resolve("incidents.csv"));
        assertEquals(FileManager.INCIDENT_HEADER, lines.get(0));
        assertEquals(2, lines.size());
    }

    @Test
    void incidentIsTheSameAfterSavingAndLoading() {
        RescueIncident saved = TestData.incident("INC-0001", AnimalType.MAMMAL, AnimalCondition.TRAPPED, 4,
                RiskLevel.MEDIUM, true, "boat;rope", TestData.TIME);
        saved.setPriority(75, PriorityCategory.CRITICAL);
        saved.assignTeam("TEAM-01");
        saved.addNote("Assigned to TEAM-01");

        fileManager.saveIncidents(List.of(saved));
        RescueIncident loaded = fileManager.loadIncidents().get(0);

        assertEquals("INC-0001", loaded.getIncidentId());
        assertEquals(AnimalType.MAMMAL, loaded.getAnimal().getType());
        assertEquals(AnimalCondition.TRAPPED, loaded.getAnimal().getCondition());
        assertEquals(4, loaded.getAnimal().getCount());
        assertEquals(RiskLevel.MEDIUM, loaded.getRiskLevel());
        assertEquals(Equipment.parseList("boat;rope", ";"), loaded.getRequirements());
        assertEquals(TestData.TIME, loaded.getReportedAt());
        assertEquals(75, loaded.getPriorityScore());
        assertEquals(PriorityCategory.CRITICAL, loaded.getCategory());
        assertEquals(IncidentStatus.ASSIGNED, loaded.getStatus());
        assertEquals("TEAM-01", loaded.getAssignedTeamId());
        assertEquals(List.of("Assigned to TEAM-01"), loaded.getNotes());
    }

    @Test
    void commasInTextDoNotBreakTheCsvColumns() {
        RescueIncident saved = new RescueIncident("INC-0001", new Animal(AnimalType.BIRD, AnimalCondition.INJURED, 1),
                "Main Street, Colombo", RiskLevel.HIGH, true, Equipment.parseList("ladder", ";"),
                new Reporter("Test, Reporter", TestData.CONTACT), TestData.TIME);

        fileManager.saveIncidents(List.of(saved));
        List<RescueIncident> loaded = fileManager.loadIncidents();

        assertEquals(1, loaded.size());
        assertEquals("Main Street  Colombo", loaded.get(0).getLocation());
    }

    @Test
    void teamIsTheSameAfterSavingAndLoading() {
        RescueTeam saved = TestData.team("TEAM-01", "BIRD;REPTILE", "bird handling;first aid", "ladder;net",
                TeamStatus.AVAILABLE, 2);

        fileManager.saveTeams(List.of(saved));
        RescueTeam loaded = fileManager.loadTeams().get(0);

        assertEquals("TEAM-01", loaded.getTeamId());
        assertEquals(saved.getAnimalTypes(), loaded.getAnimalTypes());
        assertEquals(saved.getSkills(), loaded.getSkills());
        assertEquals(saved.getEquipment(), loaded.getEquipment());
        assertEquals(2, loaded.getMaxIncidents());
        assertEquals("Test Member", loaded.getMembers().get(0).getName());
    }

    @Test
    void fullTeamIsSavedAsAvailable() {
        RescueTeam team = TestData.birdTeam("TEAM-01", 1);
        team.addWorkload();                                    // now ASSIGNED (full)

        fileManager.saveTeams(List.of(team));

        assertEquals(TeamStatus.AVAILABLE, fileManager.loadTeams().get(0).getStatus());
    }

    @Test
    void badRowsAreSkippedAndLogged() throws IOException {
        fileManager.saveIncidents(List.of(TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, "")));
        Path file = dataFolder.resolve("incidents.csv");
        String goodRow = Files.readAllLines(file).get(1);
        Files.write(file, List.of(FileManager.INCIDENT_HEADER, goodRow, "a,b", goodRow.replace("BIRD", "DRAGON")));

        List<RescueIncident> loaded = fileManager.loadIncidents();

        assertEquals(1, loaded.size());
        assertEquals(2, fileManager.getRejectedLines().size());
        assertTrue(fileManager.getRejectedLines().get(0).startsWith("incidents.csv line 3"));
        assertTrue(fileManager.getRejectedLines().get(1).startsWith("incidents.csv line 4"));
        assertTrue(Files.exists(dataFolder.resolve("error_log.txt")));
    }

    @Test
    void reportIsSavedInTheReportsFolder() throws IOException {
        Path report = fileManager.saveReport("Test report");

        assertEquals(dataFolder.resolve("reports"), report.getParent());
        assertEquals(List.of("Test report"), Files.readAllLines(report));
    }
}
