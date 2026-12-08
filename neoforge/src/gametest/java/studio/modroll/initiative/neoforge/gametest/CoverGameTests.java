package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.CoverScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class CoverGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "noCover")
    public void openLineOfSightAppliesNoCover(GameTestHelper helper) {
        CoverScenarios.openLineOfSightAppliesNoCover(helper);
    }

    @GameTest(template = TEMPLATE, batch = "halfCover")
    public void halfCoverTurnsAHitIntoAMiss(GameTestHelper helper) {
        CoverScenarios.halfCoverTurnsAHitIntoAMiss(helper);
    }

    @GameTest(template = TEMPLATE, batch = "threeQuarter")
    public void loweredThresholdsPromoteHalfToThreeQuarter(GameTestHelper helper) {
        CoverScenarios.loweredThresholdsPromoteHalfToThreeQuarter(helper);
    }

    @GameTest(template = TEMPLATE, batch = "totalCover")
    public void totalCoverRejectsTheAttackAndKeepsTheAction(GameTestHelper helper) {
        CoverScenarios.totalCoverRejectsTheAttackAndKeepsTheAction(helper);
    }

    @GameTest(template = TEMPLATE, batch = "dynamic")
    public void coverRecomputesPerAttack(GameTestHelper helper) {
        CoverScenarios.coverRecomputesPerAttack(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaCover")
    public void opportunityAttackRespectsTotalCover(GameTestHelper helper) {
        CoverScenarios.opportunityAttackRespectsTotalCover(helper);
    }

    @GameTest(template = TEMPLATE, batch = "coverOff")
    public void coverOffIgnoresWalls(GameTestHelper helper) {
        CoverScenarios.coverOffIgnoresWalls(helper);
    }

    @GameTest(template = TEMPLATE, batch = "buildCost")
    public void buildingSpendsMovementAndBlocksWhenExhausted(GameTestHelper helper) {
        CoverScenarios.buildingSpendsMovementAndBlocksWhenExhausted(helper);
    }

    @GameTest(template = TEMPLATE, batch = "buildRules")
    public void buildingRulesRespectToggleTurnAndMembership(GameTestHelper helper) {
        CoverScenarios.buildingRulesRespectToggleTurnAndMembership(helper);
    }
}
