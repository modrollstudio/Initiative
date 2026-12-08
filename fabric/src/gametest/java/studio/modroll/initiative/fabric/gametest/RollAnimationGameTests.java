package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.RollAnimationScenarios;

public class RollAnimationGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollAdvantage")
    public void advantageAnimatesBothNaturalsKeepingTheHigher(GameTestHelper helper) {
        RollAnimationScenarios.advantageAnimatesBothNaturalsKeepingTheHigher(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollDisadvantage")
    public void disadvantageAnimatesBothNaturalsKeepingTheLower(GameTestHelper helper) {
        RollAnimationScenarios.disadvantageAnimatesBothNaturalsKeepingTheLower(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollNormal")
    public void aNormalAttackAnimatesOneDie(GameTestHelper helper) {
        RollAnimationScenarios.aNormalAttackAnimatesOneDie(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollContest")
    public void aContestAnimatesBothSides(GameTestHelper helper) {
        RollAnimationScenarios.aContestAnimatesBothSides(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollEmphasis")
    public void natTwentyAndNatOneAreFlaggedForEmphasis(GameTestHelper helper) {
        RollAnimationScenarios.natTwentyAndNatOneAreFlaggedForEmphasis(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollReaction")
    public void aMobsOpportunityAttackAnimatesForTheMover(GameTestHelper helper) {
        RollAnimationScenarios.aMobsOpportunityAttackAnimatesForTheMover(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollInitiative")
    public void theInitiativeRollAnimates(GameTestHelper helper) {
        RollAnimationScenarios.theInitiativeRollAnimates(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollDisabled")
    public void disabledAnimationSendsNothingAndLeavesCombatUnchanged(GameTestHelper helper) {
        RollAnimationScenarios.disabledAnimationSendsNothingAndLeavesCombatUnchanged(helper);
    }
}
