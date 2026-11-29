package dev.coinflipintelligence.stats;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PredictionEngineTest {
    private final PredictionEngine engine = new PredictionEngine();

    @Test void noDataProducesNeutralReport() {
        PredictionReport report = engine.evaluate(0, 0);
        assertEquals(0.5, report.probabilityHeads());
        assertFalse(report.possibleDeviation());
        assertFalse(report.validatedEdge());
    }
    @Test void balancedDataDoesNotCreateEdge() {
        PredictionReport report = engine.evaluate(500, 500);
        assertFalse(report.possibleDeviation());
        assertFalse(report.validatedEdge());
    }
    @Test void biasedSyntheticSampleIsOnlyAValidationCandidate() {
        PredictionReport report = engine.evaluate(180, 20);
        assertTrue(report.possibleDeviation());
        assertFalse(report.validatedEdge());
        assertTrue(report.recommendation().contains("DA VALIDARE"));
    }
}
