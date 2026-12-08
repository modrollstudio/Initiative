package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.StandardActionScenarios;

public class StandardActionGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "dash")
    public void dashExtendsMovementAndStillStops(GameTestHelper helper) {
        StandardActionScenarios.dashExtendsMovementAndStillStops(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "dodge")
    public void dodgingTargetIsAttackedWithDisadvantage(GameTestHelper helper) {
        StandardActionScenarios.dodgingTargetIsAttackedWithDisadvantage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "mobDodge")
    public void mobAttackingADodgingPlayerRollsWithDisadvantage(GameTestHelper helper) {
        StandardActionScenarios.mobAttackingADodgingPlayerRollsWithDisadvantage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "help")
    public void helpedAllyAttacksWithAdvantageAndConsumesIt(GameTestHelper helper) {
        StandardActionScenarios.helpedAllyAttacksWithAdvantageAndConsumesIt(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "disengage")
    public void disengageSetsTheFlagAndSpendsTheAction(GameTestHelper helper) {
        StandardActionScenarios.disengageSetsTheFlagAndSpendsTheAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "dodgeAction")
    public void dodgeActionSetsTheFlagAndSpendsTheAction(GameTestHelper helper) {
        StandardActionScenarios.dodgeActionSetsTheFlagAndSpendsTheAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "standardActionOutOfTurn")
    public void outOfTurnStandardActionIsRejected(GameTestHelper helper) {
        StandardActionScenarios.outOfTurnStandardActionIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "standardActionDisabled")
    public void disabledActionIsUnavailableWithOthersUnaffected(GameTestHelper helper) {
        StandardActionScenarios.disabledActionIsUnavailableWithOthersUnaffected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "flagClear")
    public void dodgeClearsAtTheDodgersNextTurn(GameTestHelper helper) {
        StandardActionScenarios.dodgeClearsAtTheDodgersNextTurn(helper);
    }
}
