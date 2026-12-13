package wildliferescue.model;

import org.junit.jupiter.api.Test;
import wildliferescue.TestData;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.TeamUnavailableException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RescueTeamTest {

    @Test
    void teamIdMayOnlyUseLettersNumbersAndDashes() {
        assertThrows(InvalidTeamException.class, () -> TestData.birdTeam("TEAM 01", 1));
        assertEquals("TEAM-01", TestData.birdTeam("team-01", 1).getTeamId());
    }

    @Test
    void teamNeedsMembersAnimalTypesAndAPositiveMaximum() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("TEAM-01", "Team", List.of(),
                Set.of(AnimalType.BIRD), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam("TEAM-01", "Team",
                List.of(new TeamMember("Test Member", "")), Set.of(), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> TestData.birdTeam("TEAM-01", 0));
    }

    @Test
    void skillsAreComparedInLowerCase() {
        RescueTeam team = TestData.team("TEAM-01", "BIRD", "Bird Handling;FIRST AID", "", TeamStatus.AVAILABLE, 1);
        assertTrue(team.hasSkills(List.of("bird handling", "first aid")));
        assertFalse(team.hasSkills(List.of("extraction")));
    }

    @Test
    void teamBecomesAssignedWhenFullAndAvailableWhenReleased() {
        RescueTeam team = TestData.birdTeam("TEAM-01", 1);

        team.addWorkload();
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
        assertFalse(team.isAvailable());
        assertThrows(TeamUnavailableException.class, team::addWorkload);

        team.releaseWorkload();
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertEquals(0, team.getWorkload());
    }

    @Test
    void unavailableTeamCannotTakeWork() {
        RescueTeam team = TestData.team("TEAM-01", "BIRD", "bird handling", "", TeamStatus.UNAVAILABLE, 3);
        assertFalse(team.isAvailable());
        assertThrows(TeamUnavailableException.class, team::addWorkload);
    }

    @Test
    void collectionsCannotBeChangedFromOutside() {
        RescueTeam team = TestData.birdTeam("TEAM-01", 1);
        assertThrows(UnsupportedOperationException.class, () -> team.getSkills().add("flying"));
        assertThrows(UnsupportedOperationException.class, () -> team.getAnimalTypes().add(AnimalType.MAMMAL));
    }
}
