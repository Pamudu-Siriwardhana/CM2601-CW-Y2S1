package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidStatusTransitionException;
import wildliferescue.exception.MissingLocationException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class RescueIncident implements Comparable<RescueIncident> {

    private final String incidentId;
    private final Animal animal;
    private final String location;
    private RiskLevel riskLevel;
    private boolean immediateDanger;
    private final Set<Equipment> requirements;
    private final Reporter reporter;
    private final LocalDateTime reportedAt;

    private int priorityScore;
    private PriorityCategory category = PriorityCategory.LOW;
    private boolean priorityInvalid;
    private boolean needsReview;
    private IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
    private String assignedTeamId = "";
    private final List<String> notes = new ArrayList<>();

    public RescueIncident(String incidentId, Animal animal, String location, RiskLevel riskLevel, boolean immediateDanger, Set<Equipment> requirements, Reporter reporter, LocalDateTime reportedAt) {
        if (location == null || location.trim().isEmpty()){
            throw new MissingLocationException();
        }
        if (incidentId == null || incidentId.trim().isEmpty()){
            throw new InvalidInputException("Incident ID is required");
        }
        this.incidentId = incidentId.trim().toUpperCase();
        this.animal = animal;
        this.location = location.trim();
        this.riskLevel = riskLevel;
        this.immediateDanger = immediateDanger;
        this.requirements = new LinkedHashSet<>(requirements);
        this.reporter = reporter;
        this.reportedAt = reportedAt;
    }

    public void setPriority(int score, PriorityCategory category) {
        this.priorityScore = score;
        this.category = category;
        this.priorityInvalid = false;
        this.needsReview = false;
    }

    public void updateRiskDetails(boolean immediateDanger, RiskLevel riskLevel) {
        this.immediateDanger = immediateDanger;
        this.riskLevel = riskLevel;
    }

    public void markPriorityInvalid() {
        this.priorityInvalid = true;
    }

    public void markForReview() {
        this.priorityInvalid = true;
    }

    public void changeStatus(IncidentStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException(status.toString(), next.toString());
        }
        this.status = next;
        if (next == IncidentStatus.PENDING_ASSIGNMENT) {
            assignedTeamId = "";
        }
    }

    public void assignTeam(String teamId) {
        changeStatus(IncidentStatus.ASSIGNED);
        this.assignedTeamId = teamId;
    }

    public void undoAssignment() {
        this.status = IncidentStatus.PENDING_ASSIGNMENT;
        this.assignedTeamId = "";
    }

    public void restoreState(IncidentStatus status, String teamId, boolean invalid, boolean review) {
        this.status = status;
        this.assignedTeamId = teamId == null ? "" : teamId;
        this.priorityInvalid = invalid;
        this.needsReview = review;
    }

    public void addNote(String note) {
        if (note != null && !note.trim().isEmpty()) {
            notes.add(note.trim());
        }
    }

    public Set<String> getRequiredSkills() {
        Set<String> skills = new LinkedHashSet<>();
        skills.add(animal.getType().getRequiredSkill());
        if (animal.getCondition() == AnimalCondition.INJURED) {
            skills.add("first aid");
        } else if (animal.getCondition() == AnimalCondition.TRAPPED) {
            skills.add("extraction");
        }
        return skills;
    }

    @Override
    public int compareTo(RescueIncident other) {
        int byCategory = Integer.compare(category.getRank(), other.category.getRank());
        if (byCategory != 0) {
            return byCategory;
        }
        return reportedAt.compareTo(other.reportedAt);
    }

    public String getIncidentId() {
        return incidentId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public String getLocation() {
        return location;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public boolean isImmediateDanger() {
        return immediateDanger;
    }

    public Set<Equipment> getRequirements() {
        return Collections.unmodifiableSet(requirements);
    }

    public Reporter getReporter() {
        return reporter;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public int getPriorityScore() {
        return priorityScore;
    }

    public PriorityCategory getCategory() {
        return category;
    }

    public boolean isPriorityInvalid() {
        return priorityInvalid;
    }

    public boolean isNeedsReview() {
        return needsReview;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getAssignedTeamId() {
        return assignedTeamId;
    }

    public List<String> getNotes() {
        return Collections.unmodifiableList(notes);
    }

    @Override
    public String toString() {
        String flags = (priorityInvalid ? " [PRIORITY INVALID]" : "") + (needsReview ? " [REVIEW]" : "");
        String place = location.length() > 22 ? location.substring(0, 21) + "~" : location;
        return String.format("%-8s %-9s %3d  %-18s %-28s %-22s %s%s", incidentId, category, priorityScore, status, animal, place, assignedTeamId.isEmpty() ? "-" : assignedTeamId, flags);
    }
}
