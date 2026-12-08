package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.ActionScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class ActionGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "attack")
    public void attackOnYourTurnRollsTheD20(GameTestHelper helper) {
        ActionScenarios.attackOnYourTurnRollsTheD20(helper);
    }

    @GameTest(template = TEMPLATE, batch = "focusFire")
    public void focusFireLandsBothDrivenHits(GameTestHelper helper) {
        ActionScenarios.focusFireLandsBothDrivenHits(helper);
    }

    @GameTest(template = TEMPLATE, batch = "natOne")
    public void forcedNatOneMissesWithoutDamage(GameTestHelper helper) {
        ActionScenarios.forcedNatOneMissesWithoutDamage(helper);
    }

    @GameTest(template = TEMPLATE, batch = "attackReach")
    public void attackBeyondReachIsRejectedWithoutARoll(GameTestHelper helper) {
        ActionScenarios.attackBeyondReachIsRejectedWithoutARoll(helper);
    }

    @GameTest(template = TEMPLATE, batch = "actionOutOfTurn")
    public void outOfTurnAttackIsRejectedWithoutARoll(GameTestHelper helper) {
        ActionScenarios.outOfTurnAttackIsRejectedWithoutARoll(helper);
    }

    @GameTest(template = TEMPLATE, batch = "secondAttack")
    public void secondAttackInOneTurnIsRejected(GameTestHelper helper) {
        ActionScenarios.secondAttackInOneTurnIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "endTurn")
    public void explicitEndTurnAdvancesOnlyForTheActor(GameTestHelper helper) {
        ActionScenarios.explicitEndTurnAdvancesOnlyForTheActor(helper);
    }

    @GameTest(template = TEMPLATE, batch = "movement")
    public void movementBudgetIsConsumedAndEnforced(GameTestHelper helper) {
        ActionScenarios.movementBudgetIsConsumedAndEnforced(helper);
    }

    @GameTest(template = TEMPLATE, batch = "knockback")
    public void knockbackDuringNewTurnPreservesMovementBudget(GameTestHelper helper) {
        ActionScenarios.knockbackDuringNewTurnPreservesMovementBudget(helper);
    }

    @GameTest(template = TEMPLATE, batch = "exhaustedKnockback")
    public void knockbackWithExhaustedMovementIsNotClamped(GameTestHelper helper) {
        ActionScenarios.knockbackWithExhaustedMovementIsNotClamped(helper);
    }

    @GameTest(template = TEMPLATE, batch = "mobTurn")
    public void mobTurnDrivesItsAttackThroughTheApi(GameTestHelper helper) {
        ActionScenarios.mobTurnDrivesItsAttackThroughTheApi(helper);
    }

    @GameTest(template = TEMPLATE, batch = "damageCancel")
    public void vanillaDamageBetweenParticipantsIsCanceled(GameTestHelper helper) {
        ActionScenarios.vanillaDamageBetweenParticipantsIsCanceled(helper);
    }

    @GameTest(template = TEMPLATE, batch = "actionDisabled")
    public void actionsDisabledRestoresRealTimeWindows(GameTestHelper helper) {
        ActionScenarios.actionsDisabledRestoresRealTimeWindows(helper);
    }
}
