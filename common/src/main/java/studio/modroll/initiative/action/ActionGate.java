package studio.modroll.initiative.action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntSupplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.api.Action;
import studio.modroll.initiative.api.ActionCost;
import studio.modroll.initiative.api.ActionRegistry;
import studio.modroll.initiative.api.ActionRequest;
import studio.modroll.initiative.api.ActionResult;
import studio.modroll.initiative.api.ActionStatus;
import studio.modroll.initiative.api.ActionTargeting;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class ActionGate {

    private ActionGate() {}

    public static ActionResult invoke(
            ServerLevel level,
            LivingEntity actor,
            ResourceLocation id,
            ActionRequest request,
            ActionCost costOverride) {
        Optional<Action> registered = ActionRegistry.get(id);
        if (registered.isEmpty()) {
            return ActionResult.rejected(ActionStatus.DISABLED);
        }
        Action action = registered.get();
        Encounter encounter =
                EncounterManager.encounterContaining(level, actor.getUUID()).orElse(null);
        ActionCost cost = costOverride != null ? costOverride : action.cost();
        Optional<ActionStatus> unavailable = unavailableReason(encounter, actor, action, cost);
        if (unavailable.isPresent()) {
            return ActionResult.rejected(unavailable.get());
        }
        TurnBudget budget = takenOnOwnTurn(cost) ? actingBudget(encounter, actor) : null;
        Optional<ActionStatus> badTarget = targetRejection(action.targeting(), encounter, actor, request);
        if (badTarget.isPresent()) {
            return ActionResult.rejected(badTarget.get());
        }
        ActionResult result = action.perform(new EncounterActionContext(level, encounter, actor, request, id, budget));
        if (result.isPerformed()) {
            spend(encounter, actor, budget, cost, action.movementCost());
        }
        return result;
    }

    public static Optional<ActionStatus> check(
            ServerLevel level,
            LivingEntity actor,
            ResourceLocation id,
            ActionRequest request,
            ActionCost costOverride) {
        Optional<Action> registered = ActionRegistry.get(id);
        if (registered.isEmpty()) {
            return Optional.of(ActionStatus.DISABLED);
        }
        Action action = registered.get();
        Encounter encounter =
                EncounterManager.encounterContaining(level, actor.getUUID()).orElse(null);
        ActionCost cost = costOverride != null ? costOverride : action.cost();
        return unavailableReason(encounter, actor, action, cost)
                .or(() -> targetRejection(action.targeting(), encounter, actor, request));
    }

    public static Optional<ActionStatus> unavailableReason(Encounter encounter, LivingEntity actor, Action action) {
        return unavailableReason(encounter, actor, action, action.cost());
    }

    private static Optional<ActionStatus> unavailableReason(
            Encounter encounter, LivingEntity actor, Action action, ActionCost cost) {
        if (!ActionEconomy.active()) {
            return Optional.of(ActionStatus.INACTIVE);
        }
        if (!action.enabled()) {
            return Optional.of(ActionStatus.DISABLED);
        }
        if (encounter == null) {
            return Optional.of(ActionStatus.NOT_IN_ENCOUNTER);
        }
        if (!action.availableTo(actor)) {
            return Optional.of(ActionStatus.DISABLED);
        }
        boolean onOwnTurn = takenOnOwnTurn(cost);
        if (onOwnTurn && !encounter.turnOrder().isActing(actor.getUUID())) {
            return Optional.of(ActionStatus.NOT_YOUR_TURN);
        }
        if (onOwnTurn && encounter.held()) {
            return Optional.of(ActionStatus.WAITING);
        }
        boolean incapacitated = Conditions.incapacitated(actor);
        TurnBudget budget = onOwnTurn && !incapacitated ? actingBudget(encounter, actor) : null;
        boolean canSpendFromBudget = budget != null;
        boolean reactionAvailable =
                encounter.flags().reactionAvailable(actor.getUUID()) && !incapacitated && !TurnRules.slowed(actor);
        return resourceRejection(
                cost,
                canSpendFromBudget && budget.actionAvailableFor(action.id()),
                canSpendFromBudget && budget.attackAvailable(),
                canSpendFromBudget && budget.bonusActionAvailable(),
                reactionAvailable,
                canSpendFromBudget ? budget.movementRemaining() : 0.0,
                action.movementCost());
    }

    public static List<LivingEntity> validTargets(
            ServerLevel level, Encounter encounter, LivingEntity actor, ActionTargeting.Entity targeting) {
        double reach = targeting.reachBlocks().getAsDouble();
        List<LivingEntity> targets = new ArrayList<>();
        for (UUID participant : encounter.participants()) {
            if (!(level.getEntity(participant) instanceof LivingEntity candidate)) {
                continue;
            }
            if (!sideMatches(targeting.side(), encounter, actor, candidate)
                    || Concealment.hiddenFromPlayers(encounter, participant)) {
                continue;
            }
            if (withinReach(reach, actor, candidate)) {
                targets.add(candidate);
            }
        }
        return List.copyOf(targets);
    }

    static boolean takenOnOwnTurn(ActionCost cost) {
        return cost != ActionCost.REACTION;
    }

    static Optional<ActionStatus> resourceRejection(
            ActionCost cost,
            boolean actionAvailable,
            boolean attackAvailable,
            boolean bonusAvailable,
            boolean reactionAvailable,
            double movementRemaining,
            double movementCost) {
        return switch (cost) {
            case ACTION -> rejectedUnless(actionAvailable, ActionStatus.NO_ACTION);
            case ATTACK -> rejectedUnless(attackAvailable, ActionStatus.NO_ACTION);
            case BONUS_ACTION -> rejectedUnless(bonusAvailable, ActionStatus.NO_BONUS_ACTION);
            case REACTION -> rejectedUnless(reactionAvailable, ActionStatus.NO_REACTION);
            case MOVEMENT -> rejectedUnless(movementRemaining >= movementCost, ActionStatus.NO_MOVEMENT);
            case FREE -> Optional.empty();
        };
    }

    private static Optional<ActionStatus> rejectedUnless(boolean allowed, ActionStatus rejection) {
        return allowed ? Optional.empty() : Optional.of(rejection);
    }

    static Optional<ActionStatus> targetRejection(
            ActionTargeting targeting,
            boolean targetPresent,
            boolean targetValid,
            boolean positionPresent,
            double distanceSqr) {
        return switch (targeting) {
            case ActionTargeting.Entity entity -> entityRejection(entity, targetPresent, targetValid, distanceSqr);
            case ActionTargeting.Position ignored -> rejectedUnless(positionPresent, ActionStatus.INVALID_TARGET);
            case ActionTargeting.None ignored -> Optional.empty();
            case ActionTargeting.Self ignored -> Optional.empty();
        };
    }

    private static Optional<ActionStatus> entityRejection(
            ActionTargeting.Entity entity, boolean targetPresent, boolean targetValid, double distanceSqr) {
        if (!targetPresent || !targetValid) {
            return Optional.of(ActionStatus.INVALID_TARGET);
        }
        double reach = entity.reachBlocks().getAsDouble();
        boolean withinReach = unlimited(reach) || distanceSqr <= reach * reach;
        return rejectedUnless(withinReach, ActionStatus.OUT_OF_REACH);
    }

    private static Optional<ActionStatus> targetRejection(
            ActionTargeting targeting, Encounter encounter, LivingEntity actor, ActionRequest request) {
        LivingEntity target = request.target().orElse(null);
        boolean valid = targeting instanceof ActionTargeting.Entity entity
                && target != null
                && sideMatches(entity.side(), encounter, actor, target);
        return targetRejection(
                targeting,
                target != null,
                valid,
                request.position().isPresent(),
                target == null ? 0.0 : horizontalDistanceSqr(actor, target));
    }

    private static boolean sideMatches(
            ActionTargeting.Side side, Encounter encounter, LivingEntity actor, LivingEntity target) {
        if (!target.isAlive() || !encounter.contains(target.getUUID())) {
            return false;
        }
        return switch (side) {
            case ENEMY -> encounter.side(actor.getUUID()) != encounter.side(target.getUUID());
            case ALLY ->
                !actor.getUUID().equals(target.getUUID())
                        && encounter.side(actor.getUUID()) == encounter.side(target.getUUID());
            case ANY -> true;
        };
    }

    private static boolean withinReach(double reach, LivingEntity actor, LivingEntity target) {
        return unlimited(reach) || horizontalDistanceSqr(actor, target) <= reach * reach;
    }

    private static boolean unlimited(double reach) {
        return Double.isNaN(reach) || reach < 0.0;
    }

    private static double horizontalDistanceSqr(LivingEntity actor, LivingEntity target) {
        double dx = actor.getX() - target.getX();
        double dz = actor.getZ() - target.getZ();
        return dx * dx + dz * dz;
    }

    private static TurnBudget actingBudget(Encounter encounter, LivingEntity actor) {
        return ActionEconomy.budgetOf(encounter, actor);
    }

    private static void spend(
            Encounter encounter, LivingEntity actor, TurnBudget budget, ActionCost cost, double movementCost) {
        if (cost == ActionCost.REACTION) {
            encounter.flags().useReaction(actor.getUUID());
            return;
        }
        charge(budget, cost, movementCost, () -> AttackSources.perAction(actor));
    }

    static void charge(TurnBudget budget, ActionCost cost, double movementCost, IntSupplier attacksPerAction) {
        switch (cost) {
            case ACTION -> budget.useAction();
            case ATTACK -> budget.useAttack(attacksPerAction.getAsInt());
            case BONUS_ACTION -> budget.useBonusAction();
            case MOVEMENT -> budget.consumeMovement(movementCost);
            case REACTION, FREE -> {}
        }
    }
}
