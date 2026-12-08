package wildliferescue.service;

import wildliferescue.exception.AccessDeniedException;
import wildliferescue.exception.DuplicateIncidentException;
import wildliferescue.exception.IncidentNotFoundException;
import wildliferescue.model.Animal;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.UserRole;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

public class IncidentManager {

    private final Map<String, RescueIncident> incidents = new ConcurrentSkipListMap<>();
    private final AtomicInteger lastNumber = new AtomicInteger(0);
    private final PriorityCalculator calculator;

    public IncidentManager(PriorityCalculator calculator) {
        this.calculator = calculator;
    }

    public String generateIncidentId() {
        return String.format("INC-%04d", lastNumber.incrementAndGet());
    }

    public void addIncident(RescueIncident incident) {
        if (incidents.putIfAbsent(incident.getIncidentId(), incident) != null) {
            throw new DuplicateIncidentException(incident.getIncidentId());
        }
        rememberNumber(incident.getIncidentId());
    }

    private void rememberNumber(String incidentId) {
        if (incidentId.matches("INC-\\d{1,9}")) {
            int number = Integer.parseInt(incidentId.substring(4));
            lastNumber.accumulateAndGet(number, Math::max);
        }
    }

    public RescueIncident rescueIncident(Animal animal, String location, RiskLevel riskLevel, boolean immediateDanger, Set<Equipment> requirements, Reporter reporter) {
        while (true) {
            RescueIncident incident = new RescueIncident(generateIncidentId(), animal, location, riskLevel, immediateDanger, requirements, reporter, LocalDateTime.now().withNano(0));
            try {
                addIncident(incident);
            } catch (DuplicateIncidentException e) {
                continue;
            }
            calculator.assess(incident);
            return incident;
        }
    }

    public RescueIncident reassessPriority(String incidentId, boolean immediateDanger, RiskLevel riskLevel, Set<Equipment> requirements, Reporter reporter) {
        RescueIncident incident = findIncident(incidentId);
        incident.updateRiskDetails(immediateDanger, riskLevel);
        calculator.assess(incident);
        incident.addNote("Priority re-assessed: " + incident.getCategory());
        return incident;
    }

    public RescueIncident findIncident(String incidentId) {
        RescueIncident incident = incidentId == null ? null : incidents.get(incidentId.trim().toUpperCase());
        if (incident == null) {
            throw new IncidentNotFoundException(incidentId);
        }
        return incident;
    }

    public RescueIncident viewIncident(String incidentId, UserRole role, String userkey) {
        RescueIncident incident = findIncident(incidentId);
        if (role == UserRole.RESCUE_TEAM && !incident.getAssignedTeamId().equalsIgnoreCase(userkey)) {
            throw new AccessDeniedException(incident.getIncidentId() + " is not assigned to your team.");
        }
        if (role == UserRole.REPORTER && !incident.getReporter().getContact().equalsIgnoreCase(userkey.trim())) {
            throw new AccessDeniedException("The contact details do not match this report.");
        }
        return incident;
    }

    public List<RescueIncident> getAllByPriority() {
        List<RescueIncident> list = new ArrayList<>(incidents.values());
        Collections.sort(list);
        return list;
    }

    public List<RescueIncident> getPendingQueue() {
        PriorityQueue<RescueIncident> queue = new PriorityQueue<>();
        for (RescueIncident incident : incidents.values()) {
            if (incident.getStatus() == IncidentStatus.PENDING_ASSIGNMENT) {
                queue.add(incident);
            }
        }
        List<RescueIncident> ordered = new ArrayList<>();
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }
        return ordered;
    }

    public List<RescueIncident> filterByStatus(IncidentStatus status) {
        return filter(incident -> incident.getStatus() == status);
    }

    public List<RescueIncident> filterByCategory(PriorityCategory category) {
        return filter(incident -> incident.getCategory() == category);
    }

    public List<RescueIncident> getIncidentsForTeam(String teamId) {
        return filter(incident -> incident.getStatus().isActive()
                && incident.getAssignedTeamId().equalsIgnoreCase(teamId));
    }

    private List<RescueIncident> filter(Predicate<RescueIncident> condition) {
        List<RescueIncident> result = new ArrayList<>();
        for (RescueIncident incident : getAllByPriority()) {
            if (condition.test(incident)) {
                result.add(incident);
            }
        }
        return result;
    }

    public Collection<RescueIncident> getAll() {
        return incidents.values();
    }

    public void clear() {
        incidents.clear();
        lastNumber.set(0);
    }
}
