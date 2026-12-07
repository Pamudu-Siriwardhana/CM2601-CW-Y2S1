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

}
