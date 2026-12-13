package wildliferescue.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import wildliferescue.TestData;
import wildliferescue.exception.AccessDeniedException;
import wildliferescue.exception.DuplicateIncidentException;
import wildliferescue.exception.IncidentNotFoundException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.UserRole;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class IncidentManagerTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager(new PriorityCalculator());
    }

    private RescueIncident report() {
        return manager.reportIncident(new Animal(AnimalType.BIRD, AnimalCondition.INJURED, 3), "City Park",
                RiskLevel.HIGH, true, Set.of(), new Reporter("Test Reporter", TestData.CONTACT));
    }

    @Test
    void reportGivesUniqueIdsAndAPriority() {
        RescueIncident first = report();
        RescueIncident second = report();

        assertEquals("INC-0001", first.getIncidentId());
        assertEquals("INC-0002", second.getIncidentId());
        assertEquals(90, first.getPriorityScore());
        assertSame(PriorityCategory.CRITICAL, first.getCategory());
    }

    @Test
    void newIdsContinueAfterLoadedIds() {
        manager.addIncident(TestData.incident("INC-0041", AnimalType.BIRD, AnimalCondition.INJURED, ""));
        assertEquals("INC-0042", report().getIncidentId());
    }

    @Test
    void duplicateIdIsRejected() {
        manager.addIncident(TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, ""));
        assertThrows(DuplicateIncidentException.class, () ->
                manager.addIncident(TestData.incident("INC-0001", AnimalType.MAMMAL, AnimalCondition.TRAPPED, "")));
    }

    @Test
    void findIgnoresCaseAndReportsMissingIds() {
        RescueIncident incident = report();
        assertSame(incident, manager.findIncident(" inc-0001 "));
        assertThrows(IncidentNotFoundException.class, () -> manager.findIncident("INC-9999"));
    }

    @Test
    void reporterSeesOnlyTheirOwnIncident() {
        report();
        assertEquals("INC-0001",
                manager.viewIncident("INC-0001", UserRole.REPORTER, TestData.CONTACT).getIncidentId());
        assertThrows(AccessDeniedException.class,
                () -> manager.viewIncident("INC-0001", UserRole.REPORTER, "0700000000"));
    }

    @Test
    void teamSeesOnlyIncidentsAssignedToIt() {
        report().assignTeam("TEAM-01");
        assertEquals("TEAM-01",
                manager.viewIncident("INC-0001", UserRole.RESCUE_TEAM, "team-01").getAssignedTeamId());
        assertThrows(AccessDeniedException.class,
                () -> manager.viewIncident("INC-0001", UserRole.RESCUE_TEAM, "TEAM-02"));
    }

    @Test
    void pendingQueueIsCriticalFirstThenOldest() {
        RescueIncident low = TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.DISPLACED, 1,
                RiskLevel.LOW, false, "", TestData.TIME);
        RescueIncident criticalNew = TestData.incident("INC-0002", AnimalType.BIRD, AnimalCondition.INJURED, 1,
                RiskLevel.HIGH, true, "", TestData.TIME.plusHours(2));
        RescueIncident criticalOld = TestData.incident("INC-0003", AnimalType.BIRD, AnimalCondition.INJURED, 1,
                RiskLevel.HIGH, true, "", TestData.TIME.plusHours(1));
        RescueIncident assigned = TestData.incident("INC-0004", AnimalType.BIRD, AnimalCondition.INJURED, "");
        PriorityCalculator calculator = new PriorityCalculator();
        for (RescueIncident incident : List.of(low, criticalNew, criticalOld, assigned)) {
            calculator.assess(incident);
            manager.addIncident(incident);
        }
        assigned.assignTeam("TEAM-01");

        assertEquals(List.of(criticalOld, criticalNew, low), manager.getPendingQueue());
        assertEquals(List.of(assigned), manager.filterByStatus(IncidentStatus.ASSIGNED));
        assertEquals(List.of(assigned), manager.getIncidentsForTeam("TEAM-01"));
    }
}
