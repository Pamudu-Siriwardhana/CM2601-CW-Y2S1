package wildliferescue.model;

import org.junit.jupiter.api.Test;
import wildliferescue.TestData;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidStatusTransitionException;
import wildliferescue.exception.MissingLocationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static wildliferescue.model.AnimalCondition.ABANDONED;
import static wildliferescue.model.AnimalCondition.INJURED;
import static wildliferescue.model.AnimalCondition.TRAPPED;
import static wildliferescue.model.AnimalType.BIRD;
import static wildliferescue.model.AnimalType.MAMMAL;
import static wildliferescue.model.AnimalType.REPTILE;

public class RescueIncidentTest {

    @Test
    void emptyLocationIsRejected() {
        assertThrows(MissingLocationException.class, () -> new RescueIncident("INC-0001",
                new Animal(BIRD, INJURED, 1), "  ", RiskLevel.HIGH, true, Set.of(),
                new Reporter("Test Reporter", TestData.CONTACT), TestData.TIME));
    }

    @Test
    void animalCountMustBeAtLeastOne() {
        assertThrows(InvalidInputException.class, () -> new Animal(BIRD, INJURED, 0));
    }

    @Test
    void requiredSkillsDependOnTypeAndCondition() {
        assertEquals(List.of("bird handling", "first aid"),
                new ArrayList<>(TestData.incident("INC-0001", BIRD, INJURED, "").getRequiredSkills()));
        assertEquals(List.of("mammal handling", "extraction"),
                new ArrayList<>(TestData.incident("INC-0002", MAMMAL, TRAPPED, "").getRequiredSkills()));
        assertEquals(List.of("reptile handling"),
                new ArrayList<>(TestData.incident("INC-0003", REPTILE, ABANDONED, "").getRequiredSkills()));
    }

    @Test
    void newIncidentIsPendingAssignment() {
        RescueIncident incident = TestData.incident("inc-0001", BIRD, INJURED, "");
        assertEquals("INC-0001", incident.getIncidentId());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals("", incident.getAssignedTeamId());
    }

    @Test
    void cannotCompleteAnIncidentThatIsNotInProgress() {
        RescueIncident incident = TestData.incident("INC-0001", BIRD, INJURED, "");
        assertThrows(InvalidStatusTransitionException.class,
                () -> incident.changeStatus(IncidentStatus.COMPLETED));
    }

    @Test
    void returningToPendingRemovesTheTeam() {
        RescueIncident incident = TestData.incident("INC-0001", BIRD, INJURED, "");
        incident.assignTeam("TEAM-01");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("TEAM-01", incident.getAssignedTeamId());

        incident.changeStatus(IncidentStatus.PENDING_ASSIGNMENT);
        assertEquals("", incident.getAssignedTeamId());
    }

    @Test
    void sortsByCategoryThenOldestFirst() {
        RescueIncident lowOld = TestData.incident("INC-0001", BIRD, INJURED, "");
        RescueIncident criticalNew = TestData.incident("INC-0002", BIRD, INJURED, 1, RiskLevel.HIGH, true, "",
                TestData.TIME.plusHours(2));
        RescueIncident criticalOld = TestData.incident("INC-0003", BIRD, INJURED, 1, RiskLevel.HIGH, true, "",
                TestData.TIME.plusHours(1));
        lowOld.setPriority(10, PriorityCategory.LOW);
        criticalNew.setPriority(90, PriorityCategory.CRITICAL);
        criticalOld.setPriority(90, PriorityCategory.CRITICAL);

        List<RescueIncident> list = new ArrayList<>(List.of(lowOld, criticalNew, criticalOld));
        Collections.sort(list);

        assertEquals(List.of(criticalOld, criticalNew, lowOld), list);
    }

    @Test
    void notesCannotBeChangedFromOutside() {
        RescueIncident incident = TestData.incident("INC-0001", BIRD, INJURED, "");
        incident.addNote("First note");
        incident.addNote("   ");
        assertEquals(1, incident.getNotes().size());
        assertThrows(UnsupportedOperationException.class, () -> incident.getNotes().add("Hacked"));
    }
}
