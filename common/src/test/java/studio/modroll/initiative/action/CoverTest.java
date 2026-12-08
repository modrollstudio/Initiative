package studio.modroll.initiative.action;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import studio.modroll.initiative.action.Cover.Tier;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.TestConfigs;

class CoverTest {

    private static final CoverConfig COVER = TestConfigs.cover().build();

    @Test
    void noObstructionIsNoCover() {
        assertEquals(Tier.NONE, Cover.tierOf(0.0, COVER));
    }

    @Test
    void obstructionBelowHalfThresholdIsNoCover() {
        assertEquals(Tier.NONE, Cover.tierOf(0.375, COVER));
    }

    @Test
    void obstructionAtHalfThresholdIsHalfCover() {
        assertEquals(Tier.HALF, Cover.tierOf(0.5, COVER));
    }

    @Test
    void obstructionBetweenThresholdsIsHalfCover() {
        assertEquals(Tier.HALF, Cover.tierOf(0.625, COVER));
    }

    @Test
    void obstructionAtThreeQuarterThresholdIsThreeQuarterCover() {
        assertEquals(Tier.THREE_QUARTER, Cover.tierOf(0.75, COVER));
    }

    @Test
    void fullObstructionIsTotalCover() {
        assertEquals(Tier.TOTAL, Cover.tierOf(1.0, COVER));
    }

    @Test
    void thresholdsAreConfigDriven() {
        CoverConfig lenient = TestConfigs.cover()
                .with("half_cover_threshold", 0.25)
                .with("three_quarter_cover_threshold", 0.5)
                .build();
        assertEquals(Tier.HALF, Cover.tierOf(0.375, lenient));
        assertEquals(Tier.THREE_QUARTER, Cover.tierOf(0.5, lenient));
    }

    @Test
    void acBonusPerTier() {
        assertEquals(0, Cover.acBonus(Tier.NONE, COVER));
        assertEquals(2, Cover.acBonus(Tier.HALF, COVER));
        assertEquals(5, Cover.acBonus(Tier.THREE_QUARTER, COVER));
        assertEquals(5, Cover.acBonus(Tier.TOTAL, COVER));
    }
}
