package studio.modroll.initiative.action;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.AttackContext;
import studio.modroll.critfall.api.ContestContext;
import studio.modroll.critfall.api.ModifierProvider;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.combat.AttackOutcome;
import studio.modroll.critfall.api.combat.AttackResult;
import studio.modroll.critfall.api.combat.ContestResult;
import studio.modroll.critfall.api.dice.RollMode;
import studio.modroll.critfall.api.event.HazardRollEvent;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.api.ActionContext;
import studio.modroll.initiative.api.ActionCost;
import studio.modroll.initiative.api.ActionRegistry;
import studio.modroll.initiative.api.ActionRequest;
import studio.modroll.initiative.api.ActionResult;
import studio.modroll.initiative.api.ActionStatus;
import studio.modroll.initiative.api.MobTurn;
import studio.modroll.initiative.checks.ChecksBridge;
import studio.modroll.initiative.checks.ChecksIntegration;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.encounter.Provocation;
import studio.modroll.initiative.roll.RollAnimation;
import studio.modroll.initiative.roll.RollAnimationSync;

public final class ActionEconomy {

    public enum AttackStatus {
        PERFORMED,
        INACTIVE,
        NOT_IN_ENCOUNTER,
        TARGET_OUTSIDE_ENCOUNTER,
        INVALID_TARGET,
        NOT_YOUR_TURN,
        NO_ACTION,
        TOTAL_COVER,
        WAITING
    }

    public static boolean leavesToVanilla(AttackStatus status) {
        return status == AttackStatus.INACTIVE
                || status == AttackStatus.NOT_IN_ENCOUNTER
                || status == AttackStatus.TARGET_OUTSIDE_ENCOUNTER;
    }

    public record AttackAttempt(AttackStatus status, Optional<AttackResult> result) {}

    public enum ActionOutcome {
        PERFORMED,
        INACTIVE,
        DISABLED,
        NOT_IN_ENCOUNTER,
        NOT_YOUR_TURN,
        NO_ACTION,
        INVALID_TARGET,
        OUT_OF_REACH,
        MISSING_ITEM,
        WAITING
    }

    public record HideAttempt(ActionOutcome status, boolean hidden) {}

    private static final AttackResult REFUSED_AS_MISS = new AttackResult(AttackOutcome.MISS, 0, 0, 0, 0);

    private ActionEconomy() {}

    public static TurnBudget budgetOf(Encounter encounter, LivingEntity participant) {
        return encounter.budgetFor(participant, Grapples.movementBudgetFor(encounter, participant));
    }

    public static boolean active() {
        return InitiativeConfig.turns().enabled() && InitiativeConfig.actions().enabled();
    }

    public static AttackAttempt attack(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        ActionResult result = invoke(level, attacker, BuiltinActions.ATTACK, ActionRequest.of(target));
        AttackStatus status = attackStatus(result.status());
        if (status == AttackStatus.INVALID_TARGET && isRealTimeBystander(level, target)) {
            return new AttackAttempt(AttackStatus.TARGET_OUTSIDE_ENCOUNTER, Optional.empty());
        }
        return new AttackAttempt(status, result.attack());
    }

    private static boolean isRealTimeBystander(ServerLevel level, LivingEntity target) {
        return InitiativeConfig.encounters().triggerOnProvokedNeutral()
                && Provocation.isUnclaimedNeutral(level, target);
    }

    public static ActionOutcome dash(ServerLevel level, LivingEntity actor) {
        return outcome(invoke(level, actor, BuiltinActions.DASH, ActionRequest.none()));
    }

    public static ActionOutcome disengage(ServerLevel level, LivingEntity actor) {
        return outcome(invoke(level, actor, BuiltinActions.DISENGAGE, ActionRequest.none()));
    }

    public static ActionOutcome dodge(ServerLevel level, LivingEntity actor) {
        return outcome(invoke(level, actor, BuiltinActions.DODGE, ActionRequest.none()));
    }

    public static ActionOutcome help(ServerLevel level, LivingEntity actor, LivingEntity ally) {
        return outcome(invoke(level, actor, BuiltinActions.HELP, ActionRequest.of(ally)));
    }

    public static HideAttempt hide(ServerLevel level, LivingEntity actor) {
        ActionResult result = invoke(level, actor, BuiltinActions.HIDE, ActionRequest.none());
        return new HideAttempt(outcome(result), result.succeeded());
    }

    public static boolean endTurn(ServerLevel level, LivingEntity actor) {
        return invoke(level, actor, BuiltinActions.END_TURN, ActionRequest.none())
                .isPerformed();
    }

    private static ActionResult invoke(
            ServerLevel level, LivingEntity actor, ResourceLocation id, ActionRequest request) {
        return ActionRegistry.invoke(level, actor, id, request);
    }

    static ActionOutcome outcome(ActionResult result) {
        return switch (result.status()) {
            case PERFORMED -> ActionOutcome.PERFORMED;
            case DISABLED -> ActionOutcome.DISABLED;
            case NOT_IN_ENCOUNTER -> ActionOutcome.NOT_IN_ENCOUNTER;
            case NOT_YOUR_TURN -> ActionOutcome.NOT_YOUR_TURN;
            case NO_ACTION, NO_BONUS_ACTION, NO_REACTION, NO_MOVEMENT -> ActionOutcome.NO_ACTION;
            case INVALID_TARGET, TOTAL_COVER -> ActionOutcome.INVALID_TARGET;
            case OUT_OF_REACH -> ActionOutcome.OUT_OF_REACH;
            case MISSING_ITEM, HANDS_FULL -> ActionOutcome.MISSING_ITEM;
            case INACTIVE -> ActionOutcome.INACTIVE;
            case WAITING -> ActionOutcome.WAITING;
        };
    }

    private static AttackStatus attackStatus(ActionStatus status) {
        return switch (status) {
            case PERFORMED -> AttackStatus.PERFORMED;
            case NOT_IN_ENCOUNTER -> AttackStatus.NOT_IN_ENCOUNTER;
            case NOT_YOUR_TURN -> AttackStatus.NOT_YOUR_TURN;
            case NO_ACTION, NO_BONUS_ACTION, NO_REACTION, NO_MOVEMENT -> AttackStatus.NO_ACTION;
            case INVALID_TARGET, OUT_OF_REACH, MISSING_ITEM, HANDS_FULL -> AttackStatus.INVALID_TARGET;
            case TOTAL_COVER -> AttackStatus.TOTAL_COVER;
            case INACTIVE, DISABLED -> AttackStatus.INACTIVE;
            case WAITING -> AttackStatus.WAITING;
        };
    }

    static ActionResult performAttack(ActionContext context) {
        ServerLevel level = context.level();
        LivingEntity attacker = context.actor();
        LivingEntity target = context.target().orElseThrow();
        Encounter encounter = encounterOf(level, attacker);
        CoverConfig cover = InitiativeConfig.cover();
        Cover.Tier tier = Cover.against(level, attacker, target, cover);
        if (Cover.blocksAttack(tier, cover)) {
            return ActionResult.rejected(ActionStatus.TOTAL_COVER);
        }
        AttackResult result = rollAttack(level, encounter, attacker, target, Cover.acBonus(tier, cover));
        context.showRoll(result, target);
        return ActionResult.attacked(result);
    }

    static Optional<AttackContext> prepareAttack(
            ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target, AttackContext attack) {
        ActionConfig actions = InitiativeConfig.actions();
        CoverConfig cover = InitiativeConfig.cover();
        Cover.Tier tier = Cover.against(level, attacker, target, cover);
        double distance = attacker.position().distanceTo(target.position());
        boolean beyondLongRange = attack.isRanged() && distance > actions.rangedLongRangeBlocks();
        if (beyondLongRange || Cover.blocksAttack(tier, cover)) {
            return Optional.empty();
        }
        boolean advantage =
                consumeAttackerAdvantage(encounter, actions, attacker) || attack.mode() == RollMode.ADVANTAGE;
        boolean disadvantage = attack.mode() == RollMode.DISADVANTAGE
                || targetImposesDisadvantage(encounter, actions, target)
                || (attack.isRanged() && rangedShotDisadvantaged(level, encounter, attacker, distance, actions));
        AttackContext rolled = attack.withMode(resolveMode(advantage, disadvantage));
        int acBonus = Cover.acBonus(tier, cover);
        if (acBonus != 0) {
            rolled = rolled.withDefenderAcBonus(attack.defenderAcBonus() + acBonus);
        }
        return Optional.of(rolled);
    }

    private static boolean rangedShotDisadvantaged(
            ServerLevel level, Encounter encounter, LivingEntity shooter, double distance, ActionConfig actions) {
        return distance > actions.rangedNormalRangeBlocks()
                || RangedAttacks.hostileWithinReach(level, encounter, shooter, actions.attackReachBlocks());
    }

    static AttackResult attackFor(
            ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target, AttackContext attack) {
        Optional<AttackContext> prepared = prepareAttack(level, encounter, attacker, target, attack);
        if (prepared.isEmpty()) {
            return REFUSED_AS_MISS;
        }
        AttackResult result = RollService.performAttack(attacker, target, prepared.get());
        if (result.isHit()) {
            encounter.flags().breakHidden(target.getUUID());
        }
        return result;
    }

    static void openingAttack(ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target) {
        CoverConfig cover = InitiativeConfig.cover();
        int acBonus = Cover.acBonus(Cover.against(level, attacker, target, cover), cover);
        AttackResult result = rollAttack(level, encounter, attacker, target, acBonus);
        RollAnimationSync.play(
                attacker,
                target,
                RollAnimation.attack(result, attacker.getDisplayName().getString()));
    }

    private static AttackResult rollAttack(
            ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target, int acBonus) {
        RollMode mode = attackMode(encounter, InitiativeConfig.actions(), attacker, target);
        AttackResult result = rollMeleeAttack(level, attacker, target, mode, acBonus);
        if (result.isHit()) {
            encounter.flags().breakHidden(target.getUUID());
        }
        return result;
    }

    static ActionResult performDash(ActionContext context) {
        context.grantMovement(MovementSpeed.fullBudget(context.actor()));
        return ActionResult.performed();
    }

    static ActionResult performDisengage(ActionContext context) {
        flagsOf(context).setDisengaged(context.actor().getUUID());
        return ActionResult.performed();
    }

    static ActionResult performDodge(ActionContext context) {
        flagsOf(context).setDodging(context.actor().getUUID());
        return ActionResult.performed();
    }

    static ActionResult performHelp(ActionContext context) {
        flagsOf(context)
                .grantHelpAdvantage(
                        context.target().orElseThrow().getUUID(),
                        context.actor().getUUID());
        return ActionResult.performed();
    }

    static ActionResult performHide(ActionContext context) {
        if (ChecksIntegration.active()) {
            return hideWithStealthCheck(context);
        }
        LivingEntity actor = context.actor();
        Optional<LivingEntity> observer = nearestEnemy(context);
        boolean hidden = observer.isEmpty() || hideContestWon(context, observer.get(), InitiativeConfig.actions());
        if (hidden) {
            flagsOf(context).setHidden(actor.getUUID());
        }
        return ActionResult.performed(hidden);
    }

    private static ActionResult hideWithStealthCheck(ActionContext context) {
        LivingEntity actor = context.actor();
        Optional<ChecksBridge.Rolled> stealth = ChecksBridge.stealthCheck(actor);
        if (stealth.isEmpty()) {
            return ActionResult.performed(false);
        }
        RollAnimationSync.play(
                actor,
                RollAnimation.check(stealth.get().roll(), actor.getDisplayName().getString()));
        flagsOf(context).setHidden(actor.getUUID(), stealth.get().total());
        return ActionResult.performed(true);
    }

    static ActionResult performEndTurn(ActionContext context) {
        encounterOf(context.level(), context.actor()).turnOrder().endTurn();
        return ActionResult.performed();
    }

    private static boolean hideContestWon(ActionContext context, LivingEntity observer, ActionConfig actions) {
        ContestContext contest = ContestContext.of(actions.hideStealthBonus(), actions.hideObserverPerceptionBonus());
        ContestResult result = RollService.contest(context.actor(), observer, contest);
        context.showRoll(result, observer);
        return result.initiatorWins();
    }

    private static RollMode attackMode(
            Encounter encounter, ActionConfig actions, LivingEntity attacker, LivingEntity target) {
        return resolveMode(
                consumeAttackerAdvantage(encounter, actions, attacker),
                targetImposesDisadvantage(encounter, actions, target));
    }

    static boolean consumeAttackerAdvantage(Encounter encounter, ActionConfig actions, LivingEntity attacker) {
        boolean helpAdvantage = actions.help() && encounter.flags().consumeHelpAdvantage(attacker.getUUID());
        boolean hiddenAdvantage = actions.hide() && encounter.flags().consumeHidden(attacker.getUUID());
        return helpAdvantage || hiddenAdvantage;
    }

    static boolean targetImposesDisadvantage(Encounter encounter, ActionConfig actions, LivingEntity target) {
        boolean targetDodging = actions.dodge() && dodging(encounter, target);
        boolean targetHidden = actions.hide() && encounter.flags().isHidden(target.getUUID());
        return targetDodging || targetHidden;
    }

    static boolean dodging(Encounter encounter, LivingEntity entity) {
        return encounter.flags().isDodging(entity.getUUID())
                && !Conditions.incapacitated(entity)
                && !Conditions.immobilized(entity);
    }

    public static void dodgeSave(HazardRollEvent event) {
        LivingEntity target = event.target();
        if (!active()
                || !InitiativeConfig.actions().dodge()
                || target == null
                || !(target.level() instanceof ServerLevel level)
                || !isDexteritySave(event)) {
            return;
        }
        EncounterManager.encounterContaining(level, target.getUUID())
                .filter(encounter -> dodging(encounter, target))
                .ifPresent(encounter -> event.grantAdvantage());
    }

    private static boolean isDexteritySave(HazardRollEvent event) {
        return event.save()
                .map(save -> save.saveKey().equals(ModifierProvider.DEXTERITY_SAVE))
                .orElse(false);
    }

    static RollMode resolveMode(boolean advantage, boolean disadvantage) {
        if (advantage == disadvantage) {
            return RollMode.NORMAL;
        }
        return advantage ? RollMode.ADVANTAGE : RollMode.DISADVANTAGE;
    }

    static AttackResult rollMeleeAttack(
            ServerLevel level, LivingEntity attacker, LivingEntity target, RollMode mode, int defenderAcBonus) {
        DamageSource source = attacker instanceof Player player
                ? level.damageSources().playerAttack(player)
                : level.damageSources().mobAttack(attacker);
        AttackContext ctx =
                AttackContext.melee(source, attacker.getMainHandItem()).withMode(mode);
        if (defenderAcBonus != 0) {
            ctx = ctx.withDefenderAcBonus(defenderAcBonus);
        }
        return RollService.performAttack(attacker, target, ctx);
    }

    static Encounter encounterOf(ServerLevel level, LivingEntity actor) {
        return EncounterManager.encounterContaining(level, actor.getUUID()).orElseThrow();
    }

    static EncounterFlags flagsOf(ActionContext context) {
        return encounterOf(context.level(), context.actor()).flags();
    }

    static Optional<LivingEntity> nearestEnemy(ActionContext context) {
        LivingEntity actor = context.actor();
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : context.participants()) {
            if (!context.areEnemies(actor, candidate)) {
                continue;
            }
            double distance = candidate.distanceToSqr(actor);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return Optional.ofNullable(nearest);
    }

    public static void tick(ServerLevel level, Encounter encounter) {
        if (!active()) {
            return;
        }
        UUID current = encounter.turnOrder().currentTurn().orElse(null);
        if (current == null || !(level.getEntity(current) instanceof LivingEntity actor) || !actor.isAlive()) {
            return;
        }
        RangedAttacks.forgetGoneArrows(level, encounter);
        Grapples.reconcile(level, encounter);
        PassivePerception.revealHidersSpottedBy(encounter, actor);
        LivingEntity mount = actingMount(level, encounter, current);
        LivingEntity mover = mount != null ? mount : actor;
        trackMovement(level, encounter, mover, budgetOf(encounter, mover));
        if (encounter.held()) {
            return;
        }
        boolean riderDone = takeTurn(level, encounter, actor);
        boolean mountDone = mount == null || mountTurnDone(level, encounter, mount);
        if (riderDone && mountDone) {
            encounter.turnOrder().endTurn();
        }
    }

    private static boolean mountTurnDone(ServerLevel level, Encounter encounter, LivingEntity mount) {
        boolean ownTurnOver = takeTurn(level, encounter, mount);
        boolean followsItsRider = customTurnOf(mount).isEmpty();
        return ownTurnOver || followsItsRider;
    }

    private static Optional<MobTurn> customTurnOf(LivingEntity participant) {
        return participant instanceof Mob mob ? CustomMobTurns.handlerFor(mob) : Optional.empty();
    }

    private static LivingEntity actingMount(ServerLevel level, Encounter encounter, UUID rider) {
        UUID mount = encounter.turnOrder().mountOf(rider).orElse(null);
        return mount != null && level.getEntity(mount) instanceof LivingEntity entity && entity.isAlive()
                ? entity
                : null;
    }

    private static boolean takeTurn(ServerLevel level, Encounter encounter, LivingEntity participant) {
        TurnBudget budget = budgetOf(encounter, participant);
        if (Conditions.incapacitated(participant)) {
            return true;
        }
        int tick = budget.advanceTick();
        if (participant instanceof Mob mob) {
            Optional<MobTurn> customTurn = CustomMobTurns.handlerFor(mob);
            if (customTurn.isPresent()) {
                return runCustomTurn(mob, customTurn.get(), budget, tick);
            }
            driveMobTurn(level, encounter, mob, budget, tick);
        }
        return turnSpent(participant, budget, InitiativeConfig.actions());
    }

    private static boolean runCustomTurn(Mob mob, MobTurn handler, TurnBudget budget, int tick) {
        if (!budget.customTurnFinished()
                && runHandler(mob, handler, new MobTurn.Turn(tick, budget.movementRemaining()))) {
            budget.finishCustomTurn();
        }
        return budget.customTurnFinished();
    }

    private static boolean runHandler(Mob mob, MobTurn handler, MobTurn.Turn turn) {
        try {
            return handler.tick(mob, turn);
        } catch (RuntimeException e) {
            Initiative.LOG.error("A mob turn handler failed on {}; its turn ends", mob, e);
            return true;
        }
    }

    private static void trackMovement(ServerLevel level, Encounter encounter, LivingEntity actor, TurnBudget budget) {
        Vec3 pos = actor.position();
        Vec3 anchor = encounter.movementAnchor();
        boolean teleported = encounter.consumeTeleport();
        boolean knockedBack = actor.hurtTime > 0 && !teleported;
        if (anchor == null || knockedBack || Launches.inFlight(actor)) {
            encounter.setMovementAnchor(pos);
            return;
        }
        double horizontalDistance = Math.hypot(pos.x - anchor.x, pos.z - anchor.z);
        if (horizontalDistance == 0.0) {
            return;
        }
        if (horizontalDistance > budget.movementRemaining()) {
            budget.consumeMovement(budget.movementRemaining());
            Teleports.moveAsInitiative(actor, anchor);
            return;
        }
        budget.consumeMovement(horizontalDistance);
        encounter.setMovementAnchor(pos);
        if (!teleported) {
            Reactions.onMovedWithinTurn(level, encounter, actor, anchor, pos);
        }
    }

    private static void driveMobTurn(ServerLevel level, Encounter encounter, Mob mob, TurnBudget budget, int tick) {
        if (!budget.attackAvailable() || !budget.attackReadyAt(tick)) {
            return;
        }
        Optional<LivingEntity> nearest = nearestVisibleEnemy(level, encounter, mob);
        if (nearest.isEmpty()) {
            return;
        }
        LivingEntity target = nearest.get();
        if (encounter.isAlly(mob.getUUID())
                && (mob.getTarget() == null
                        || !encounter.isHostile(mob.getTarget().getUUID()))) {
            mob.setTarget(target);
        }
        boolean attacked = RangedAttacks.shootsOnItsTurn(mob)
                ? RangedAttacks.shoot(level, encounter, mob, target)
                : mob.isWithinMeleeAttackRange(target)
                        && ActionGate.invoke(
                                        level, mob, BuiltinActions.ATTACK, ActionRequest.of(target), ActionCost.ATTACK)
                                .isPerformed();
        if (attacked) {
            budget.holdAttacksUntil(tick + InitiativeConfig.actions().mobAttackSpacingTicks());
        }
    }

    static Optional<LivingEntity> nearestVisibleEnemy(ServerLevel level, Encounter encounter, LivingEntity actor) {
        Encounter.Side side = encounter.side(actor.getUUID());
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (UUID participant : encounter.participants()) {
            if (encounter.side(participant) == side || Concealment.hides(encounter, participant)) {
                continue;
            }
            if (!(level.getEntity(participant) instanceof LivingEntity candidate) || !candidate.isAlive()) {
                continue;
            }
            double distance = candidate.distanceToSqr(actor);
            if (distance < best) {
                best = distance;
                nearest = candidate;
            }
        }
        return Optional.ofNullable(nearest);
    }

    static boolean turnSpent(LivingEntity actor, TurnBudget budget, ActionConfig actions) {
        if (budget.attackAvailable()) {
            return false;
        }
        if (actor instanceof Player) {
            return actions.endTurnWhenSpent() && budget.movementExhausted();
        }
        return actions.mobEndTurnWhenSpent();
    }

    public static boolean replacesVanillaDamage(LivingEntity target, DamageSource source) {
        if (!active() || RollService.isDrivenDamage(target)) {
            return false;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == target) {
            return false;
        }
        if (EncounterManager.allyJoinsInstead(level, attacker, target)) {
            return true;
        }
        if (OpeningAttacks.intercept(level, attacker, target, source)) {
            return true;
        }
        long now = level.getGameTime();
        Encounter encounter =
                EncounterManager.encounterContaining(level, attacker.getUUID()).orElse(null);
        boolean bothFoughtBeforeThisHit = encounter != null
                && encounter.contains(target.getUUID())
                && encounter.joinedBefore(attacker.getUUID(), now)
                && encounter.joinedBefore(target.getUUID(), now);
        if (!bothFoughtBeforeThisHit) {
            return false;
        }
        RangedAttacks.land(level, encounter, attacker, target, source);
        return true;
    }

    public static boolean actingMovementExhausted(ServerLevel level, Encounter encounter) {
        if (!active()) {
            return false;
        }
        UUID current = encounter.turnOrder().currentTurn().orElse(null);
        if (current == null) {
            return false;
        }
        UUID mover = encounter.turnOrder().mountOf(current).orElse(current);
        if (!(level.getEntity(mover) instanceof LivingEntity entity)) {
            return false;
        }
        return budgetOf(encounter, entity).movementExhausted();
    }

    public static void sendRejection(Player player, AttackStatus status) {
        rejectionKey(status)
                .ifPresent(key ->
                        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true));
    }

    private static Optional<String> rejectionKey(AttackStatus status) {
        return switch (status) {
            case NOT_YOUR_TURN -> Optional.of("initiative.action.not_your_turn");
            case NO_ACTION -> Optional.of("initiative.action.no_action");
            case INVALID_TARGET -> Optional.of("initiative.action.invalid_target");
            case TOTAL_COVER -> Optional.of("initiative.action.total_cover");
            case WAITING -> Optional.of("initiative.action.waiting");
            case PERFORMED, INACTIVE, NOT_IN_ENCOUNTER, TARGET_OUTSIDE_ENCOUNTER -> Optional.empty();
        };
    }
}
