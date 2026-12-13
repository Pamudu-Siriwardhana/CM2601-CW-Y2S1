package wildliferescue.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import wildliferescue.TestData;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RiskLevel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

public class PriorityCalculatorTest {

    private final PriorityCalculatorTest calculator = new PriorityCalculatorTest();

    @ParameterizedTest(name = "{0}, {1} animal(s), {2} risk, danger {3} -> {4} {5}")
    @CsvSource({
            "INJURED,   3, HIGH,   true,  90, CRITICAL",
            "TRAPPED,   1, HIGH,   true,  80, CRITICAL",
            "INJURED,   1, LOW,    true,  70, CRITICAL",
            "INJURED,   2, MEDIUM, false, 50, HIGH",
            "ABANDONED, 6, MEDIUM, false, 45, MEDIUM",
            "ABANDONED, 1, LOW,    false, 30, MEDIUM",
            "DISPLACED, 1, LOW,    false, 20, LOW"
    })
    void calculatesScoreAndCategory(String condition, int count, String risk, boolean danger,
                                    int expectedScore, String expectedCategory) {
        RescueIncident incident = TestData.incident("INC-0001", AnimalType.BIRD,
                AnimalCondition.fromText(condition), count, RiskLevel.fromText(risk), danger, "", TestData.TIME);

        calculator.assess(incident);

        assertEquals(expectedScore, incident.getPriorityScore());
        assertSame(PriorityCategory.fromText(expectedCategory), incident.getCategory());
        assertFalse(incident.isNeedsReview());
        assertFalse(incident.isPriorityInvalid());
    }

    @ParameterizedTest(name = "{0} animal(s) -> {1} points")
    @CsvSource({"1, 5", "2, 10", "5, 10", "6, 15", "40, 15"})
    void numberOfAnimalsPoints(int count, int expectedPoints) {
        RescueIncident incident = TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, count,
                RiskLevel.LOW, false, "", TestData.TIME);
        assertEquals(expectedPoints, calculator.scoreCount(incident));
    }

    @Test
    void reassessmentClearsTheReviewFlag() {
        RescueIncident incident = TestData.incident("INC-0001", AnimalType.BIRD, AnimalCondition.INJURED, "");
        incident.markForReview();

        calculator.assess(incident);

        assertFalse(incident.isNeedsReview());
    }
}
