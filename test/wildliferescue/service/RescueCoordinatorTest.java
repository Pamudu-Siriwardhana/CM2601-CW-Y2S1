package wildliferescue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import wildliferescue.TestData;
import wildliferescue.exception.AccessDeniedException;
import wildliferescue.exception.DuplicateTeamException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidStatusTransitionException;
import wildliferescue.file.FileManager;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.ReportType;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamStatus;
import wildliferescue.model.UserRole;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RescueCoordinatorTest {

    @TempDir
    Path dataFolder;

    private RescueCoordinator coordinator;

    @BeforeEach
    void setUp() {
        coordinator = new RescueCoordinator(new FileManager(dataFolder));
        coordinator.loadData();
    }

    /** Report Incident: an injured bird that needs a ladder. */
    private RescueIncident reportInjuredBird() {
        return coordinator.reportIncident(new Animal(AnimalType.BIRD, AnimalCondition.INJURED, 3), "City Park",
                RiskLevel.HIGH, true, Equipment.parseList("ladder", ";"),
                new Reporter("Test Reporter", TestData.CONTACT));
    }

    @Test
    void reportIncidentSavesItToTheFile() {
        RescueIncident incident = reportInjuredBird();

        assertEquals("INC-0001", incident.getIncidentId());
        assertEquals("", coordinator.getLastFileError());
        assertTrue(Files.exists(dataFolder.resolve("incidents.csv")));
    }

    @Test
    void registerTeamRejectsADuplicateId() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));

        assertTrue(Files.exists(dataFolder.resolve("teams.csv")));
        assertThrows(DuplicateTeamException.class, () -> coordinator.registerTeam(TestData.birdTeam("team-01", 2)));
    }

    @Test
    void updateTeamKeepsTheWorkload() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 3));
        reportInjuredBird();
        coordinator.assignTeam("INC-0001", "TEAM-01");

        coordinator.updateTeam(TestData.birdTeam("TEAM-01", 5));

        assertEquals(1, coordinator.findTeam("TEAM-01").getWorkload());
        assertEquals(5, coordinator.findTeam("TEAM-01").getMaxIncidents());
    }

    @Test
    void searchFindsTheSuitableTeam() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));
        coordinator.registerTeam(TestData.team("TEAM-02", "MAMMAL", "mammal handling", "", TeamStatus.AVAILABLE, 1));
        reportInjuredBird();

        List<RescueTeam> teams = coordinator.searchAvailableTeams("INC-0001");

        assertEquals(1, teams.size());
        assertEquals("TEAM-01", teams.get(0).getTeamId());
    }

    @Test
    void assignThenCompleteReleasesTheTeam() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));
        RescueIncident incident = reportInjuredBird();

        coordinator.assignTeam("INC-0001", "TEAM-01");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals(TeamStatus.ASSIGNED, coordinator.findTeam("TEAM-01").getStatus());

        coordinator.updateIncidentStatus("INC-0001", IncidentStatus.IN_PROGRESS, "On site", UserRole.RESCUE_TEAM,
                "TEAM-01");
        coordinator.updateIncidentStatus("INC-0001", IncidentStatus.COMPLETED, "Released", UserRole.RESCUE_TEAM,
                "TEAM-01");

        assertEquals(IncidentStatus.COMPLETED, incident.getStatus());
        assertEquals(TeamStatus.AVAILABLE, coordinator.findTeam("TEAM-01").getStatus());
        assertEquals(0, coordinator.findTeam("TEAM-01").getWorkload());
    }

    @Test
    void onlyPendingIncidentsCanBeSearched() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));
        reportInjuredBird();
        coordinator.assignTeam("INC-0001", "TEAM-01");

        assertThrows(InvalidInputException.class, () -> coordinator.searchAvailableTeams("INC-0001"));
    }

    @Test
    void statusUpdatesFollowTheRules() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));
        reportInjuredBird();
        coordinator.assignTeam("INC-0001", "TEAM-01");

        assertThrows(AccessDeniedException.class, () -> coordinator.updateIncidentStatus("INC-0001",
                IncidentStatus.IN_PROGRESS, "", UserRole.REPORTER, ""));
        assertThrows(AccessDeniedException.class, () -> coordinator.updateIncidentStatus("INC-0001",
                IncidentStatus.IN_PROGRESS, "", UserRole.RESCUE_TEAM, "TEAM-02"));
        assertThrows(AccessDeniedException.class, () -> coordinator.updateIncidentStatus("INC-0001",
                IncidentStatus.PENDING_ASSIGNMENT, "", UserRole.RESCUE_TEAM, "TEAM-01"));
        assertThrows(InvalidStatusTransitionException.class, () -> coordinator.updateIncidentStatus("INC-0001",
                IncidentStatus.COMPLETED, "", UserRole.RESCUE_TEAM, "TEAM-01"));
    }

    @Test
    void savedDataIsLoadedAgainWithWorkloads() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 1));
        reportInjuredBird();
        coordinator.assignTeam("INC-0001", "TEAM-01");

        RescueCoordinator restarted = new RescueCoordinator(new FileManager(dataFolder));
        String summary = restarted.loadData();

        assertEquals("Loaded 1 incident(s) and 1 team(s). Rejected 0 record(s).", summary);
        assertEquals(1, restarted.findTeam("TEAM-01").getWorkload());
        assertEquals(TeamStatus.ASSIGNED, restarted.findTeam("TEAM-01").getStatus());
    }

    @Test
    void highestPriorityPendingNeedsAPendingIncident() {
        assertThrows(InvalidInputException.class, () -> coordinator.getHighestPriorityPending());

        reportInjuredBird();
        assertEquals("INC-0001", coordinator.getHighestPriorityPending().getIncidentId());
    }

    @Test
    void reportRejectsAStartDateAfterTheEndDate() {
        assertThrows(InvalidInputException.class, () -> coordinator.generateReport(ReportType.BOTH,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void reportCountsOnlyTheChosenType() {
        coordinator.registerTeam(TestData.birdTeam("TEAM-01", 2));
        reportInjuredBird();
        reportInjuredBird();
        coordinator.assignTeam("INC-0001", "TEAM-01");
        coordinator.updateIncidentStatus("INC-0001", IncidentStatus.IN_PROGRESS, "", UserRole.RESCUE_TEAM,
                "TEAM-01");
        coordinator.updateIncidentStatus("INC-0001", IncidentStatus.COMPLETED, "", UserRole.RESCUE_TEAM,
                "TEAM-01");

        assertTrue(coordinator.generateReport(ReportType.COMPLETED, null, null).contains("Total incidents: 1"));
        assertTrue(coordinator.generateReport(ReportType.PENDING, null, null).contains("Total incidents: 1"));
        assertTrue(coordinator.generateReport(ReportType.BOTH, null, null).contains("Total incidents: 2"));
    }
}
