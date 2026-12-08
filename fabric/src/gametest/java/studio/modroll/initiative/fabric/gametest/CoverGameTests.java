package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.CoverScenarios;

public class CoverGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "noCover")
    public void openLineOfSightAppliesNoCover(GameTestHelper helper) {
        CoverScenarios.openLineOfSightAppliesNoCover(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "halfCover")
    public void halfCoverTurnsAHitIntoAMiss(GameTestHelper helper) {
        CoverScenarios.halfCoverTurnsAHitIntoAMiss(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "threeQuarter")
    public void loweredThresholdsPromoteHalfToThreeQuarter(GameTestHelper helper) {
        CoverScenarios.loweredThresholdsPromoteHalfToThreeQuarter(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "totalCover")
    public void totalCoverRejectsTheAttackAndKeepsTheAction(GameTestHelper helper) {
        CoverScenarios.totalCoverRejectsTheAttackAndKeepsTheAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "dynamic")
    public void coverRecomputesPerAttack(GameTestHelper helper) {
        CoverScenarios.coverRecomputesPerAttack(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaCover")
    public void opportunityAttackRespectsTotalCover(GameTestHelper helper) {
        CoverScenarios.opportunityAttackRespectsTotalCover(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "coverOff")
    public void coverOffIgnoresWalls(GameTestHelper helper) {
        CoverScenarios.coverOffIgnoresWalls(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "buildCost")
    public void buildingSpendsMovementAndBlocksWhenExhausted(GameTestHelper helper) {
        CoverScenarios.buildingSpendsMovementAndBlocksWhenExhausted(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "buildRules")
    public void buildingRulesRespectToggleTurnAndMembership(GameTestHelper helper) {
        CoverScenarios.buildingRulesRespectToggleTurnAndMembership(helper);
    }
}
