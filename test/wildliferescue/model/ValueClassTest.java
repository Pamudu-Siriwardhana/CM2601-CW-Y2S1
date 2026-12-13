package wildliferescue.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import wildliferescue.exception.InvalidAnimalTypeException;
import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.exception.InvalidTeamException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ValueClassTest {

    @Test
    void fromTextIgnoresCaseAndSpaces() {
        assertSame(AnimalType.BIRD, AnimalType.fromText("  bird "));
        assertSame(IncidentStatus.IN_PROGRESS, IncidentStatus.fromText("in progress"));
        assertSame(TeamStatus.UNAVAILABLE, TeamStatus.fromText("Unavailable"));
    }

    @Test
    void unknownTextThrowsTheMatchingException() {
        assertThrows(InvalidAnimalTypeException.class, () -> AnimalType.fromText("Dragon"));
        assertThrows(InvalidPriorityException.class, () -> AnimalCondition.fromText("Sleepy"));
        assertThrows(InvalidPriorityException.class, () -> RiskLevel.fromText(""));
        assertThrows(InvalidTeamException.class, () -> TeamStatus.fromText("Busy"));
    }

    @Test
    void eachValueKeepsItsOwnData() {
        assertEquals("bird handling", AnimalType.BIRD.getRequiredSkill());
        assertEquals(30, AnimalCondition.INJURED.getPoints());
        assertEquals(20, RiskLevel.HIGH.getPoints());
        assertEquals(4, AnimalType.values().size());
    }

    @ParameterizedTest(name = "score {0} is {1}")
    @CsvSource({
            "100, CRITICAL",
            "70,  CRITICAL",
            "69,  HIGH",
            "50,  HIGH",
            "49,  MEDIUM",
            "30,  MEDIUM",
            "29,  LOW",
            "0,   LOW"
    })
    void scoreMapsToCategory(int score, String category) {
        assertSame(PriorityCategory.fromText(category), PriorityCategory.fromScore(score));
    }

    @Test
    void negativeScoreIsInvalid() {
        assertThrows(InvalidPriorityException.class, () -> PriorityCategory.fromScore(-1));
    }

    @Test
    void allowedStatusChanges() {
        assertTrue(IncidentStatus.PENDING_ASSIGNMENT.canMoveTo(IncidentStatus.ASSIGNED));
        assertTrue(IncidentStatus.ASSIGNED.canMoveTo(IncidentStatus.IN_PROGRESS));
        assertTrue(IncidentStatus.IN_PROGRESS.canMoveTo(IncidentStatus.COMPLETED));
        assertTrue(IncidentStatus.IN_PROGRESS.canMoveTo(IncidentStatus.PENDING_ASSIGNMENT));
        assertTrue(IncidentStatus.ASSIGNED.canMoveTo(IncidentStatus.CANCELLED));
    }

    @Test
    void forbiddenStatusChanges() {
        assertFalse(IncidentStatus.PENDING_ASSIGNMENT.canMoveTo(IncidentStatus.COMPLETED));
        assertFalse(IncidentStatus.ASSIGNED.canMoveTo(IncidentStatus.COMPLETED));
        assertFalse(IncidentStatus.COMPLETED.canMoveTo(IncidentStatus.IN_PROGRESS));
        assertFalse(IncidentStatus.CANCELLED.canMoveTo(IncidentStatus.PENDING_ASSIGNMENT));
    }

    @Test
    void statusIsShownInTitleCase() {
        assertEquals("Pending Assignment", IncidentStatus.PENDING_ASSIGNMENT.toString());
        assertTrue(IncidentStatus.IN_PROGRESS.isActive());
        assertFalse(IncidentStatus.COMPLETED.isActive());
    }
}
