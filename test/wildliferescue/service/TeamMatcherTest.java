package wildliferescue.service;

import org.junit.jupiter.api.Test;
import wildliferescue.TestData;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.TeamStatus;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TeamMatcherTest {

    private final TeamMatcher matcher = new TeamMatcher();

    private final RescueIncident injuredBird =
            TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, "ladder");

    @Test
    void onlySuitableTeamsAreReturned() {
        RescueTeam suitable = TestData.birdTeam("TEAM-01", 2);
        RescueTeam unavailable = TestData.team("TEAM-02", "BIRD", "bird handling;first aid", "ladder",
                TeamStatus.UNAVAILABLE, 2);
        RescueTeam noLadder = TestData.team("TEAM-03", "BIRD", "bird handling;first aid", "net",
                TeamStatus.AVAILABLE, 2);
        RescueTeam noFirstAid = TestData.team("TEAM-04", "BIRD", "bird handling", "ladder", TeamStatus.AVAILABLE, 2);
        RescueTeam mammalsOnly = TestData.team("TEAM-05", "MAMMAL", "bird handling;first aid", "ladder",
                TeamStatus.AVAILABLE, 2);

        List<RescueTeam> result = matcher.findSuitableTeams(injuredBird,
                List.of(suitable, unavailable, noLadder, noFirstAid, mammalsOnly));

        assertEquals(List.of(suitable), result);
    }

    @Test
    void bestMatchIsMostSpecialisedThenLowestWorkload() {
        RescueTeam general = TestData.team("TEAM-01", "BIRD;MAMMAL", "bird handling;first aid", "ladder",
                TeamStatus.AVAILABLE, 3);
        RescueTeam busyBird = TestData.birdTeam("TEAM-02", 3);
        RescueTeam freeBird = TestData.birdTeam("TEAM-03", 3);
        busyBird.addWorkload();

        List<RescueTeam> result = matcher.findSuitableTeams(injuredBird, List.of(general, busyBird, freeBird));

        assertEquals(List.of(freeBird, busyBird, general), result);
    }

    @Test
    void noSuitableTeamGivesAnEmptyList() {
        assertTrue(matcher.findSuitableTeams(injuredBird, List.of()).isEmpty());
    }

    @Test
    void searchesSeveralIncidentsConcurrently() {
        RescueIncident trappedMammal =
                TestData.incident("INC-0002", AnimalType.MAMMAL, AnimalCondition.TRAPPED, "boat");
        RescueTeam birdTeam = TestData.birdTeam("TEAM-01", 1);

        Map<String, List<RescueTeam>> result =
                matcher.searchConcurrently(List.of(injuredBird, trappedMammal), List.of(birdTeam));

        assertEquals(List.of("INC-0001", "INC-0002"), List.copyOf(result.keySet()));
        assertEquals(List.of(birdTeam), result.get("INC-0001"));
        assertTrue(result.get("INC-0002").isEmpty());
    }

    @Test
    void checkAssignmentExplainsWhyATeamCannotBeUsed() {
        assertDoesNotThrow(() -> matcher.checkAssignment(TestData.birdTeam("TEAM-01", 1), injuredBird));

        assertThrows(TeamUnavailableException.class, () -> matcher.checkAssignment(
                TestData.team("TEAM-02", "BIRD", "bird handling;first aid", "ladder", TeamStatus.UNAVAILABLE, 1),
                injuredBird));
        assertThrows(InvalidTeamException.class, () -> matcher.checkAssignment(
                TestData.team("TEAM-03", "MAMMAL", "bird handling;first aid", "ladder", TeamStatus.AVAILABLE, 1),
                injuredBird));
        assertThrows(MissingEquipmentException.class, () -> matcher.checkAssignment(
                TestData.team("TEAM-04", "BIRD", "bird handling;first aid", "net", TeamStatus.AVAILABLE, 1),
                injuredBird));
    }
}
