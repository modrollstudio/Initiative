package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.ActionScenarios;

public class ActionGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "attack")
    public void attackOnYourTurnRollsTheD20(GameTestHelper helper) {
        ActionScenarios.attackOnYourTurnRollsTheD20(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "focusFire")
    public void focusFireLandsBothDrivenHits(GameTestHelper helper) {
        ActionScenarios.focusFireLandsBothDrivenHits(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "natOne")
    public void forcedNatOneMissesWithoutDamage(GameTestHelper helper) {
        ActionScenarios.forcedNatOneMissesWithoutDamage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "attackReach")
    public void attackBeyondReachIsRejectedWithoutARoll(GameTestHelper helper) {
        ActionScenarios.attackBeyondReachIsRejectedWithoutARoll(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "actionOutOfTurn")
    public void outOfTurnAttackIsRejectedWithoutARoll(GameTestHelper helper) {
        ActionScenarios.outOfTurnAttackIsRejectedWithoutARoll(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "secondAttack")
    public void secondAttackInOneTurnIsRejected(GameTestHelper helper) {
        ActionScenarios.secondAttackInOneTurnIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "endTurn")
    public void explicitEndTurnAdvancesOnlyForTheActor(GameTestHelper helper) {
        ActionScenarios.explicitEndTurnAdvancesOnlyForTheActor(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "movement")
    public void movementBudgetIsConsumedAndEnforced(GameTestHelper helper) {
        ActionScenarios.movementBudgetIsConsumedAndEnforced(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "knockback")
    public void knockbackDuringNewTurnPreservesMovementBudget(GameTestHelper helper) {
        ActionScenarios.knockbackDuringNewTurnPreservesMovementBudget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "exhaustedKnockback")
    public void knockbackWithExhaustedMovementIsNotClamped(GameTestHelper helper) {
        ActionScenarios.knockbackWithExhaustedMovementIsNotClamped(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "mobTurn")
    public void mobTurnDrivesItsAttackThroughTheApi(GameTestHelper helper) {
        ActionScenarios.mobTurnDrivesItsAttackThroughTheApi(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "damageCancel")
    public void vanillaDamageBetweenParticipantsIsCanceled(GameTestHelper helper) {
        ActionScenarios.vanillaDamageBetweenParticipantsIsCanceled(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "actionDisabled")
    public void actionsDisabledRestoresRealTimeWindows(GameTestHelper helper) {
        ActionScenarios.actionsDisabledRestoresRealTimeWindows(helper);
    }
}
