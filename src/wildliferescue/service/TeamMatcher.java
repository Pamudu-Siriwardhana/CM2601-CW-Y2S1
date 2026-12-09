package wildliferescue.service;

import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

public class TeamMatcher {

    private static final Logger LOGGER = Logger.getLogger(TeamMatcher.class.getName());

    public List<RescueTeam> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        List<RescueTeam> suitable = new ArrayList<>();
        for (RescueTeam team : teams) {
            try {
                team.validate();
            } catch (InvalidTeamException e) {
                LOGGER.warning("Skipped an invalid team record: " + e.getMessage());
                continue;
            }
            if (isSuitable(team, incident)) {
                suitable.add(team);
            }
        }

        suitable.sort(Comparator.comparingInt((RescueTeam t) -> t.getAnimalTypes().size()).thenComparingInt(RescueTeam::getWorkload).thenComparing(RescueTeam::getTeamId));
        return suitable;
    }

    private boolean isSuitable(RescueTeam team, RescueIncident incident) {
        return team.isAvailable() && team.canHandle(incident.getAnimal().getType()) && team.hasSkills(incident.getRequiredSkills()) && team.hasEquipment(incident.getRequirements());
    }

    public Map<String, List<RescueTeam>> searchConcurrently(List<RescueIncident> incidents,
                                                            Collection<RescueTeam> teams) {
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, incidents.size()));
        Map<String, List<RescueTeam>> results = new LinkedHashMap<>();
        try {
            Map<String, CompletableFuture<List<RescueTeam>>> searches = new LinkedHashMap<>();
            for (RescueIncident incident : incidents) {
                searches.put(incident.getIncidentId(),
                        CompletableFuture.supplyAsync(() -> findSuitableTeams(incident, teams), pool));
            }
            for (Map.Entry<String, CompletableFuture<List<RescueTeam>>> search : searches.entrySet()) {
                try {
                    results.put(search.getKey(), search.getValue().join());
                } catch (CompletionException e) {
                    LOGGER.warning("Search failed for " + search.getKey() + ": " + e.getCause());
                    results.put(search.getKey(), new ArrayList<>());
                }
            }
        } finally {
            pool.shutdown();
        }
        return results;
    }

    public void checkAssignment(RescueTeam team, RescueIncident incident) {
        if (!team.isAvailable()) {
            throw new TeamUnavailableException(team.getTeamId() + " is " + team.getStatus()
                    + " with " + team.getWorkload() + "/" + team.getMaxIncidents() + " incidents.");
        }
        if (!team.canHandle(incident.getAnimal().getType())) {
            throw new InvalidTeamException(team.getTeamId() + " does not handle "
                    + incident.getAnimal().getType());
        }
        if (!team.hasSkills(incident.getRequiredSkills())) {
            throw new InvalidTeamException(team.getTeamId() + " lacks the skills "
                    + incident.getRequiredSkills());
        }
        if (!team.hasEquipment(incident.getRequirements())) {
            throw new MissingEquipmentException(team.getTeamId() + " needs "
                    + incident.getRequirements() + " but has " + team.getEquipment());
        }
    }
}