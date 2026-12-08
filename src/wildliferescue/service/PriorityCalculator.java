package wildliferescue.service;

import wildliferescue.exception.InvalidPriorityException;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.RescueIncident;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class PriorityCalculator {

    private static final int DANGER_POINTS = 30;
    private static final int TIMEOUT_SECONDS = 2;

    public void assess(RescueIncident incident) {
        try {
            validateInputs(incident);
        } catch (InvalidPriorityException e) {
            incident.markPriorityInvalid();
            throw e;
        }
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CompletableFuture<Integer> condition = CompletableFuture.supplyAsync(() -> scoreCondition(incident), pool);
            CompletableFuture<Integer> danger = CompletableFuture.supplyAsync(() -> scoreDanger(incident), pool);
            CompletableFuture<Integer> count = CompletableFuture.supplyAsync(() -> scoreCount(incident), pool);
            CompletableFuture<Integer> risk = CompletableFuture.supplyAsync(() -> scoreRisk(incident), pool);

            CompletableFuture.allOf(condition, danger, count, risk).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            int total = condition.join() + danger.join() + count.join() + risk.join();
            incident.setPriority(total, PriorityCategory.fromScore(total));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            useFallbackPriority(incident);
        } catch (ExecutionException | TimeoutException e) {
            useFallbackPriority(incident);
        } finally {
            pool.shutdown();
        }
    }

    int scoreCondition(RescueIncident incident) {
        return incident.getAnimal().getCondition().getPoints();
    }

    int scoreDanger(RescueIncident incident) {
        return incident.isImmediateDanger() ? DANGER_POINTS : 0;
    }

    int scoreCount(RescueIncident incident) {
        int count = incident.getAnimal().getCount();
        if (count == 1) {
            return 5;
        }
        return count <= 5 ? 10 : 15;
    }

    int scoreRisk(RescueIncident incident) {
        return incident.getRiskLevel().getPoints();
    }

    private void validateInputs(RescueIncident incident) {
        if (incident.getAnimal().getCondition() == null) {
            throw new InvalidPriorityException("Animal condition is missing");
        }
        if (incident.getAnimal().getCount() < 1) {
            throw new InvalidPriorityException("Number of animals cannot below 1");
        }
        if (incident.getRiskLevel() == null) {
            throw new InvalidPriorityException("Location Risk level is missing");
        }
    }

    private void useFallbackPriority(RescueIncident incident) {
        incident.setPriority(PriorityCategory.HIGH.getMinScore(), PriorityCategory.HIGH);
        incident.markForReview();
    }
}
