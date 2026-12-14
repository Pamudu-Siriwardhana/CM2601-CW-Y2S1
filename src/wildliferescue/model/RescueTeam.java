package wildliferescue.model;

import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.TeamUnavailableException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class RescueTeam {

    private final String teamId;
    private final String name;
    private final List<TeamMember> members;
    private final Set<AnimalType> animalTypes;
    private final Set<String> skills;
    private final Set<Equipment> equipment;
    private final int maxIncidents;
    private TeamStatus status;
    private int workload;

    public RescueTeam(String teamId, String name, List<TeamMember> members, Set<AnimalType> animalTypes, Set<String> skills, Set<Equipment> equipment, TeamStatus status, int maxIncidents) {
        this.teamId = teamId == null ? "" : teamId.trim().toUpperCase();
        this.name = name == null ? "" : name.trim();
        this.members = new ArrayList<>(members);
        this.animalTypes = new LinkedHashSet<>(animalTypes);
        this.skills = new LinkedHashSet<>();
        for (String skill : skills) {
            if (!skill.trim().isEmpty()) {
                this.skills.add(skill.trim().toLowerCase());
            }
        }
        this.equipment = new LinkedHashSet<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
        validate();
    }

    public void validate() {
        if (!teamId.matches("[A-Z0-9-]+")){
            throw new InvalidTeamException("Team ID is required (letters, numbers and - only)");
        }
        if (name.isEmpty()) {
            throw new InvalidTeamException("Team name is required");
        }
        if (members.isEmpty()) {
            throw new InvalidTeamException(teamId + " has no members");
        }
        if (animalTypes.isEmpty()) {
            throw new InvalidTeamException(teamId + " has no animal category");
        }
        if (maxIncidents < 1){
            throw new InvalidTeamException("Maximum incidents must be 1 or more");
        }
    }

    public boolean canHandle(AnimalType type){
        return animalTypes.contains(type);
    }

    public boolean hasSkills(Collection<String> required){
        return skills.containsAll(required);
    }

    public boolean hasEquipment(Collection<Equipment> required) {
        return equipment.containsAll(required);
    }

    public boolean isAvailable() {
        return status == TeamStatus.AVAILABLE && workload < maxIncidents;
    }

    public synchronized void addWorkload() {
        if (!isAvailable()) {
            throw new TeamUnavailableException(teamId + " is " + status + " with " + workload + "/" + maxIncidents + " incidents");
        }
        workload++;
        if (workload >= maxIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public synchronized void releaseWorkload() {
        if (workload > 0) {
            workload--;
        }
        if (status == TeamStatus.ASSIGNED) {
            status = TeamStatus.AVAILABLE;
        }
    }

    public void restoreWorkload(int activeIncidents) {
        this.workload = activeIncidents;
        if (status == TeamStatus.AVAILABLE && workload >= maxIncidents) {
            status = TeamStatus.ASSIGNED;
        }
    }

    public void setStatus(TeamStatus status) {
        this.status = status;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getName() {
        return name;
    }

    public List<TeamMember> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public Set<AnimalType> getAnimalTypes() {
        return Collections.unmodifiableSet(animalTypes);
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public Set<Equipment> getEquipment() {
        return Collections.unmodifiableSet(equipment);
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public TeamStatus getStatus() {
        return status;
    }

    public int getWorkload() {
        return workload;
    }

    @Override
    public String toString() {
        return String.format("%-8s %-24s %-11s %d/%d %s equipment: %s", teamId, name, status, workload, maxIncidents, animalTypes, equipment);
    }
}
