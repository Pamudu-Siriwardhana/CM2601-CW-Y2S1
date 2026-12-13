package wildliferescue;

import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamMember;
import wildliferescue.model.TeamStatus;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class TestData {

    public static final LocalDateTime TIME = LocalDateTime.of(2026, 1, 10, 9, 0);
    public static final String CONTACT = "0771234567";

    private TestData() {
    }

    public static RescueIncident incident(String id, AnimalType type, AnimalCondition condition, String equipment) {
        return incident(id, type, condition, 1, RiskLevel.HIGH, true, equipment, TIME);
    }

    public static RescueIncident incident(String id, AnimalType type, AnimalCondition condition, int count,
                                          RiskLevel risk, boolean danger, String equipment, LocalDateTime time) {
        return new RescueIncident(id, new Animal(type, condition, count), "City Park", risk, danger,
                Equipment.parseList(equipment, ";"), new Reporter("Test Reporter", CONTACT), time);
    }

    public static RescueTeam team(String id, String types, String skills, String equipment,
                                  TeamStatus status, int maxIncidents) {
        Set<AnimalType> animalTypes = new LinkedHashSet<>();
        for (String type : types.split(";")) {
            animalTypes.add(AnimalType.fromText(type));
        }
        return new RescueTeam(id, "Team " + id, List.of(new TeamMember("Test Member", "Leader")), animalTypes,
                new LinkedHashSet<>(Arrays.asList(skills.split(";"))), Equipment.parseList(equipment, ";"),
                status, maxIncidents);
    }

    public static RescueTeam birdTeam(String id, int maxIncidents) {
        return team(id, "BIRD", "bird handling;first aid", "ladder", TeamStatus.AVAILABLE, maxIncidents);
    }
}
