package studio.modroll.initiative.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import studio.modroll.initiative.api.ActionCost;
import studio.modroll.initiative.api.ActionStatus;
import studio.modroll.initiative.api.ActionTargeting;
import studio.modroll.initiative.api.ActionTargeting.Side;

class ActionGateTest {

    private static Optional<ActionStatus> resource(ActionCost cost, boolean available) {
        return ActionGate.resourceRejection(
                cost, available, available, available, available, available ? 6.0 : 0.0, 1.0);
    }

    @Test
    void eachCostReportsItsOwnShortage() {
        assertEquals(Optional.of(ActionStatus.NO_ACTION), resource(ActionCost.ACTION, false));
        assertEquals(Optional.of(ActionStatus.NO_BONUS_ACTION), resource(ActionCost.BONUS_ACTION, false));
        assertEquals(Optional.of(ActionStatus.NO_REACTION), resource(ActionCost.REACTION, false));
        assertEquals(Optional.of(ActionStatus.NO_MOVEMENT), resource(ActionCost.MOVEMENT, false));
        assertEquals(Optional.of(ActionStatus.NO_ACTION), resource(ActionCost.ATTACK, false));
    }

    @Test
    void anAvailableResourceIsNotRejected() {
        assertEquals(Optional.empty(), resource(ActionCost.ACTION, true));
        assertEquals(Optional.empty(), resource(ActionCost.BONUS_ACTION, true));
        assertEquals(Optional.empty(), resource(ActionCost.REACTION, true));
        assertEquals(Optional.empty(), resource(ActionCost.MOVEMENT, true));
        assertEquals(Optional.empty(), resource(ActionCost.ATTACK, true));
    }

    @Test
    void anAttackLeftOpensTheAttackAfterTheActionIsSpent() {
        assertEquals(
                Optional.empty(), ActionGate.resourceRejection(ActionCost.ATTACK, false, true, false, false, 0.0, 0.0));
        assertEquals(
                Optional.of(ActionStatus.NO_ACTION),
                ActionGate.resourceRejection(ActionCost.ACTION, false, true, false, false, 0.0, 0.0));
    }

    @Test
    void anAttackChargesThePoolBeforeTheAction() {
        TurnBudget budget = new TurnBudget();
        budget.reset(6.0);
        ActionGate.charge(budget, ActionCost.ATTACK, 0.0, () -> 2);
        assertFalse(budget.actionAvailable());
        assertEquals(1, budget.attacksLeft());
        ActionGate.charge(budget, ActionCost.ATTACK, 0.0, () -> 2);
        assertFalse(budget.attackAvailable());
    }

    @Test
    void aBonusActionCostLeavesTheActionAlone() {
        assertEquals(
                Optional.of(ActionStatus.NO_BONUS_ACTION),
                ActionGate.resourceRejection(ActionCost.BONUS_ACTION, true, true, false, true, 6.0, 0.0));
        TurnBudget budget = new TurnBudget();
        budget.reset(6.0);
        ActionGate.charge(budget, ActionCost.BONUS_ACTION, 0.0, () -> 1);
        assertTrue(budget.actionAvailable());
        assertFalse(budget.bonusActionAvailable());
    }

    @Test
    void freeCostsNeverReject() {
        assertEquals(Optional.empty(), resource(ActionCost.FREE, false));
    }

    @Test
    void movementIsComparedAgainstTheDeclaredCost() {
        assertEquals(
                Optional.empty(),
                ActionGate.resourceRejection(ActionCost.MOVEMENT, false, false, false, false, 2.0, 2.0));
        assertEquals(
                Optional.of(ActionStatus.NO_MOVEMENT),
                ActionGate.resourceRejection(ActionCost.MOVEMENT, false, false, false, false, 1.9, 2.0));
    }

    @Test
    void onlyReactionsSkipTheTurnGate() {
        assertFalse(ActionGate.takenOnOwnTurn(ActionCost.REACTION));
        assertTrue(ActionGate.takenOnOwnTurn(ActionCost.ACTION));
        assertTrue(ActionGate.takenOnOwnTurn(ActionCost.BONUS_ACTION));
        assertTrue(ActionGate.takenOnOwnTurn(ActionCost.MOVEMENT));
        assertTrue(ActionGate.takenOnOwnTurn(ActionCost.FREE));
        assertTrue(ActionGate.takenOnOwnTurn(ActionCost.ATTACK));
    }

    @Test
    void entityTargetingRejectsAnAbsentOrInvalidTarget() {
        ActionTargeting targeting = ActionTargeting.entity(Side.ENEMY);
        assertEquals(
                Optional.of(ActionStatus.INVALID_TARGET),
                ActionGate.targetRejection(targeting, false, false, false, 0.0));
        assertEquals(
                Optional.of(ActionStatus.INVALID_TARGET),
                ActionGate.targetRejection(targeting, true, false, false, 0.0));
    }

    @Test
    void entityTargetingRejectsOutOfReach() {
        ActionTargeting targeting = ActionTargeting.entity(Side.ENEMY, () -> 3.0);
        assertEquals(Optional.empty(), ActionGate.targetRejection(targeting, true, true, false, 9.0));
        assertEquals(
                Optional.of(ActionStatus.OUT_OF_REACH), ActionGate.targetRejection(targeting, true, true, false, 9.01));
    }

    @Test
    void anUndeclaredReachNeverRejects() {
        ActionTargeting targeting = ActionTargeting.entity(Side.ENEMY);
        assertEquals(Optional.empty(), ActionGate.targetRejection(targeting, true, true, false, 4096.0));
    }

    @Test
    void selfAndNoneTargetingNeverReject() {
        assertEquals(Optional.empty(), ActionGate.targetRejection(ActionTargeting.self(), false, false, false, 0.0));
        assertEquals(Optional.empty(), ActionGate.targetRejection(ActionTargeting.none(), false, false, false, 0.0));
    }

    @Test
    void positionTargetingNeedsAPosition() {
        assertEquals(
                Optional.of(ActionStatus.INVALID_TARGET),
                ActionGate.targetRejection(ActionTargeting.position(), false, false, false, 0.0));
        assertEquals(Optional.empty(), ActionGate.targetRejection(ActionTargeting.position(), false, false, true, 0.0));
    }
}
