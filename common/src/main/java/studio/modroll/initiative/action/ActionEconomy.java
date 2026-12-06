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

/**
 * The turn actions and the per-tick turn reconcile. Every action runs through
 * {@link ActionRegistry}; the methods here are the callers' front door (loader hooks, mob turns) and
 * narrow the registry's {@link ActionStatus} down to the coarser outcomes those callers act on.
 * Initiative is the sole combat driver inside encounters: participant-on-participant vanilla damage
 * is canceled unless it is Critfall's own driven hurt, which the public
 * {@code RollService.isDrivenDamage} reports.
 */
public final class ActionEconomy {

    /** Outcome of an attack swing, as the loaders' attack hooks read it. */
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

    /** The swing is vanilla's: Initiative is not driving this one and must not cancel it. */
    public static boolean leavesToVanilla(AttackStatus status) {
        return status == AttackStatus.INACTIVE
                || status == AttackStatus.NOT_IN_ENCOUNTER
                || status == AttackStatus.TARGET_OUTSIDE_ENCOUNTER;
    }

    public record AttackAttempt(AttackStatus status, Optional<AttackResult> result) {}

    /** Outcome of a standard action (Dash, Disengage, Dodge, Help); mirrors the attack rejections. */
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

    private ActionEconomy() {}

    /**
     * An acting participant's budget. Its movement is the participant's own speed-scaled budget,
     * fixed as the turn starts; a grappled participant's turn starts with none.
     */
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

    /**
     * A neutral mob outside the fight is not a target the economy can drive — it is not in the turn
     * order — but refusing the swing would deadlock provocation, since that swing is what turns the
     * mob hostile and pulls it in. So it falls back to a plain vanilla hit, exactly like the one
     * that starts an encounter in the first place: no roll driven, no action spent. The rejection is
     * read first, so the turn and economy still gate the swing; only the target check is relaxed.
     */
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

    /**
     * The Attack action. Cover is recomputed here rather than gated by the pipeline because a total
     * miss of line must leave the turn's action intact — the pipeline charges only performed actions.
     */
    static ActionResult performAttack(ActionContext context) {
        ServerLevel level = context.level();
        LivingEntity attacker = context.actor();
        LivingEntity target = context.target().orElseThrow();
        Encounter encounter = encounterOf(level, attacker);
        CoverConfig cover = InitiativeConfig.cover();
        Cover.Tier tier = Cover.against(level, attacker, target, cover);
        if (tier == Cover.Tier.TOTAL && cover.totalCoverBlocksAttack()) {
            return ActionResult.rejected(ActionStatus.TOTAL_COVER);
        }
        AttackResult result = rollAttack(level, encounter, attacker, target, Cover.acBonus(tier, cover));
        context.showRoll(result, target);
        return ActionResult.attacked(result);
    }

    /**
     * A mod action's attack before it rolls: the Attack action's mode combined with the attack's own the 5e way, a
     * projectile or thrown attack's range rules, and cover. Null for what can't be attacked at all: past long range, or
     * into total cover that blocks attacks.
     */
    static AttackContext prepareAttack(
            ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target, AttackContext attack) {
        ActionConfig actions = InitiativeConfig.actions();
        CoverConfig cover = InitiativeConfig.cover();
        Cover.Tier tier = Cover.against(level, attacker, target, cover);
        double range = attacker.position().distanceTo(target.position());
        if ((attack.isRanged() && range > actions.rangedLongRangeBlocks())
                || (tier == Cover.Tier.TOTAL && cover.totalCoverBlocksAttack())) {
            return null;
        }
        boolean advantage = spendAttackerAdvantage(encounter, actions, attacker) || attack.mode() == RollMode.ADVANTAGE;
        boolean disadvantage = attack.mode() == RollMode.DISADVANTAGE
                || targetImposesDisadvantage(encounter, actions, target)
                || attack.isRanged()
                        && (range > actions.rangedNormalRangeBlocks()
                                || RangedAttacks.hostileWithinReach(
                                        level, encounter, attacker, actions.attackReachBlocks()));
        AttackContext rolled = attack.withMode(resolveMode(advantage, disadvantage));
        int acBonus = Cover.acBonus(tier, cover);
        if (acBonus != 0) {
            rolled = rolled.withDefenderAcBonus(attack.defenderAcBonus() + acBonus);
        }
        return rolled;
    }

    /** A mod action's attack, rolled and landed: what can't be attacked at all rolls nothing and misses. */
    static AttackResult attackFor(
            ServerLevel level, Encounter encounter, LivingEntity attacker, LivingEntity target, AttackContext attack) {
        AttackContext prepared = prepareAttack(level, encounter, attacker, target, attack);
        if (prepared == null) {
            return new AttackResult(AttackOutcome.MISS, 0, 0, 0, 0);
        }
        AttackResult result = RollService.performAttack(attacker, target, prepared);
        if (result.isHit()) {
            encounter.flags().breakHidden(target.getUUID());
        }
        return result;
    }

    /**
     * An outsider's joining swing, rolled as the turn attack it counts as: the Attack action's roll,
     * mode and cover bonus, shown the same way. The swing has already landed in the world, so there
     * is no turn, action or total-cover refusal to ask about — only the dice.
     */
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
        AttackResult result = drive(level, attacker, target, mode, acBonus);
        if (result.isHit()) {
            encounter.flags().breakHidden(target.getUUID());
        }
        return result;
    }

    /** Dash: extra movement equal to the actor's full budget, spending the action. */
    static ActionResult performDash(ActionContext context) {
        context.grantMovement(MovementSpeed.fullBudget(context.actor()));
        return ActionResult.performed();
    }

    /** Disengage: sets the flag opportunity attacks read. */
    static ActionResult performDisengage(ActionContext context) {
        flagsOf(context).setDisengaged(context.actor().getUUID());
        return ActionResult.performed();
    }

    /** Dodge: attacks against this participant roll with disadvantage until its next turn. */
    static ActionResult performDodge(ActionContext context) {
        flagsOf(context).setDodging(context.actor().getUUID());
        return ActionResult.performed();
    }

    /** Help: grants an ally advantage on its next attack. */
    static ActionResult performHelp(ActionContext context) {
        flagsOf(context)
                .grantHelpAdvantage(
                        context.target().orElseThrow().getUUID(),
                        context.actor().getUUID());
        return ActionResult.performed();
    }

    /**
     * Hide: a Stealth-vs-Perception contest against the nearest hostile observer. With Checks active
     * the hider instead rolls Stealth and hides; the total is kept for {@link PassivePerception} to
     * check each enemy against on its turn.
     */
    static ActionResult performHide(ActionContext context) {
        if (ChecksIntegration.active()) {
            return hideWithStealthCheck(context);
        }
        LivingEntity actor = context.actor();
        LivingEntity observer = nearestEnemy(context);
        boolean hidden = observer == null || hideContestWon(context, observer, InitiativeConfig.actions());
        if (hidden) {
            flagsOf(context).setHidden(actor.getUUID());
        }
        return ActionResult.performed(hidden);
    }

    /**
     * Unopposed, so the roll is shown straight through the sync: no opponent for {@code showRoll}. A
     * Stealth check a check event listener canceled rolled nothing: the Hide fails, and no dice are shown.
     */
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

    /**
     * The driven roll mode for this attack. Advantage: a Help grant or the attacker's own hidden
     * state (both consumed here, even if the roll ends up canceled, since attacking spends them).
     * Disadvantage: the target is Dodging or is itself hidden — a hidden participant is hard to hit
     * (the target's hidden is only peeked here; it breaks separately when a hit lands). Multiple
     * disadvantage sources (Dodge and hidden) do not stack beyond a single disadvantage (5e), and
     * advantage and disadvantage cancel to a normal roll. Each source is honored only while its
     * action is enabled, so turning one off cleanly restores the plain roll.
     */
    private static RollMode attackMode(
            Encounter encounter, ActionConfig actions, LivingEntity attacker, LivingEntity target) {
        return resolveMode(
                spendAttackerAdvantage(encounter, actions, attacker),
                targetImposesDisadvantage(encounter, actions, target));
    }

    /** The attacker's own advantage sources, Help and hiding, which attacking spends. */
    static boolean spendAttackerAdvantage(Encounter encounter, ActionConfig actions, LivingEntity attacker) {
        boolean helpAdvantage = actions.help() && encounter.flags().consumeHelpAdvantage(attacker.getUUID());
        boolean hiddenAdvantage = actions.hide() && encounter.flags().consumeHidden(attacker.getUUID());
        return helpAdvantage || hiddenAdvantage;
    }

    /** The target's own disadvantage sources, Dodge and hiding, which are only read. */
    static boolean targetImposesDisadvantage(Encounter encounter, ActionConfig actions, LivingEntity target) {
        boolean targetDodging = actions.dodge() && dodging(encounter, target);
        boolean targetHidden = actions.hide() && encounter.flags().isHidden(target.getUUID());
        return targetDodging || targetHidden;
    }

    /** A Dodge lasts while its dodger can act and move. */
    static boolean dodging(Encounter encounter, LivingEntity entity) {
        return encounter.flags().isDodging(entity.getUUID())
                && !Conditions.incapacitated(entity)
                && !Conditions.immobilized(entity);
    }

    /** Dodge gives advantage on DEX saves too. */
    public static void dodgeSave(HazardRollEvent event) {
        LivingEntity target = event.target();
        if (!active()
                || !InitiativeConfig.actions().dodge()
                || target == null
                || !(target.level() instanceof ServerLevel level)
                || event.save()
                        .filter(save -> save.saveKey().equals(ModifierProvider.DEXTERITY_SAVE))
                        .isEmpty()) {
            return;
        }
        EncounterManager.encounterContaining(level, target.getUUID())
                .filter(encounter -> dodging(encounter, target))
                .ifPresent(encounter -> event.grantAdvantage());
    }

    static RollMode resolveMode(boolean advantage, boolean disadvantage) {
        if (advantage == disadvantage) {
            return RollMode.NORMAL;
        }
        return advantage ? RollMode.ADVANTAGE : RollMode.DISADVANTAGE;
    }

    static AttackResult drive(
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

    /** The nearest hostile participant, found through the action context alone. */
    static LivingEntity nearestEnemy(ActionContext context) {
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
        return nearest;
    }

    /**
     * Per-tick reconcile for the acting participant and a mount acting with it: budget, movement
     * clamp, mob turn, auto-end. The pair is one body, so it moves once, measured on the mount, and
     * the turn ends when both are done.
     */
    public static void tick(ServerLevel level, Encounter encounter) {
        if (!active()) {
            return;
        }
        UUID current = encounter.turnOrder().currentTurn().orElse(null);
        if (current == null || !(level.getEntity(current) instanceof LivingEntity actor) || !actor.isAlive()) {
            return;
        }
        RangedAttacks.forgetLanded(level, encounter);
        Grapples.reconcile(level, encounter);
        PassivePerception.revealHidersSpottedBy(encounter, actor);
        LivingEntity mount = actingMount(level, encounter, current);
        LivingEntity mover = mount != null ? mount : actor;
        trackMovement(level, encounter, mover, budgetOf(encounter, mover));
        if (encounter.held()) {
            return;
        }
        boolean done = takeTurn(level, encounter, actor, false);
        if (mount != null) {
            done = takeTurn(level, encounter, mount, done) && done;
        }
        if (done) {
            encounter.turnOrder().endTurn();
        }
    }

    private static LivingEntity actingMount(ServerLevel level, Encounter encounter, UUID rider) {
        UUID mount = encounter.turnOrder().mountOf(rider).orElse(null);
        return mount != null && level.getEntity(mount) instanceof LivingEntity entity && entity.isAlive()
                ? entity
                : null;
    }

    /**
     * One tick of one participant's part in the turn; true once it is done. A mount on Initiative's
     * own turn is done once its rider is, since it can't move by itself.
     */
    private static boolean takeTurn(
            ServerLevel level, Encounter encounter, LivingEntity participant, boolean riderDone) {
        TurnBudget budget = budgetOf(encounter, participant);
        if (Conditions.incapacitated(participant)) {
            return true;
        }
        int tick = budget.nextTick();
        MobTurn handler = participant instanceof Mob mob ? CustomMobTurns.handlerFor(mob) : null;
        if (handler != null) {
            if (!budget.done()
                    && runHandler((Mob) participant, handler, new MobTurn.Turn(tick, budget.movementRemaining()))) {
                budget.finish();
            }
            return budget.done();
        }
        if (participant instanceof Mob mob) {
            driveMobTurn(level, encounter, mob, budget, tick);
        }
        return riderDone || turnSpent(participant, budget, InitiativeConfig.actions());
    }

    /** A handler that throws ends its turn, so one broken mod can't stall the fight. */
    private static boolean runHandler(Mob mob, MobTurn handler, MobTurn.Turn turn) {
        try {
            return handler.tick(mob, turn);
        } catch (RuntimeException e) {
            Initiative.LOG.error("A mob turn handler failed on {}; its turn ends", mob, e);
            return true;
        }
    }

    /**
     * Movement is measured horizontally against the last in-budget position; a tick that would
     * overshoot burns the remaining budget and reverts the actor — a hard stop at the edge.
     * Vertical movement is free. Re-anchor throughout the hurt window so knockback continuing
     * into the actor's turn neither consumes movement nor gets reverted by an exhausted budget —
     * unless the actor teleported: an ender pearl hurts its thrower as it lands, and the distance
     * it covered is movement all the same. A teleport is no walk away from anyone's reach, so it
     * provokes no opportunity attack.
     */
    private static void trackMovement(ServerLevel level, Encounter encounter, LivingEntity actor, TurnBudget budget) {
        Vec3 pos = actor.position();
        Vec3 anchor = encounter.movementAnchor();
        boolean teleported = encounter.consumeTeleport();
        if (anchor == null || (actor.hurtTime > 0 && !teleported) || Launches.inFlight(actor)) {
            encounter.setMovementAnchor(pos);
            return;
        }
        double delta = Math.hypot(pos.x - anchor.x, pos.z - anchor.z);
        if (delta == 0.0) {
            return;
        }
        if (delta <= budget.movementRemaining()) {
            budget.consumeMovement(delta);
            encounter.setMovementAnchor(pos);
            if (!teleported) {
                Reactions.onMovedWithinTurn(level, encounter, actor, anchor, pos);
            }
        } else {
            budget.consumeMovement(budget.movementRemaining());
            Teleports.moveAsInitiative(actor, anchor);
        }
    }

    /**
     * Initiative's own mob turn: the Attack action's attacks on the nearest enemy — a shot once it is
     * in range and sight for a mob with a bow, crossbow or trident in hand, a melee swing once it is
     * in reach for any other. A mob's attacks always come from the pool, whatever
     * {@code single_attack_per_turn} says, and wait {@code mob_attack_spacing_ticks} between them so
     * each roll shows.
     */
    private static void driveMobTurn(ServerLevel level, Encounter encounter, Mob mob, TurnBudget budget, int tick) {
        if (!budget.attackAvailable() || !budget.attackReadyAt(tick)) {
            return;
        }
        LivingEntity target = nearestEnemy(level, encounter, mob);
        if (target == null) {
            return;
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

    /** The mob turn's target: the nearest enemy it can see, so never a hidden one. */
    static LivingEntity nearestEnemy(ServerLevel level, Encounter encounter, LivingEntity actor) {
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
        return nearest;
    }

    /**
     * Mobs are done once their action and its attacks are spent; players keep the turn while movement
     * remains. A player ends the turn by clicking End Turn, so the player half defaults off — auto-end
     * is convenience there, while a mob has no UI to click and keeps its own toggle on.
     */
    static boolean turnSpent(LivingEntity actor, TurnBudget budget, ActionConfig actions) {
        if (budget.attackAvailable()) {
            return false;
        }
        if (actor instanceof Player) {
            return actions.endTurnWhenSpent() && budget.movementExhausted();
        }
        return actions.mobEndTurnWhenSpent();
    }

    /**
     * Participant-on-participant vanilla damage is Initiative's to drive, so it is canceled while
     * the economy is active — except Critfall's own driven hurt, which {@code isDrivenDamage}
     * reports while {@code performAttack} is applying rolled damage to the target. Membership is
     * read as of the previous tick ({@link Encounter#joinedBefore}), so the encounter-forming hit —
     * which joins both sides mid-hurt — still lands as plain vanilla damage on every loader. The
     * arrow of a ranged attack is canceled the same way, and its roll is driven here in its place
     * ({@link RangedAttacks#land}). An outsider's hit on someone already in the fight is its turn's
     * attack, and is canceled and rolled the same way ({@link OpeningAttacks}). True means the
     * loader cancels the hurt.
     */
    public static boolean interceptVanillaDamage(LivingEntity target, DamageSource source) {
        if (!active() || RollService.isDrivenDamage(target)) {
            return false;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == target) {
            return false;
        }
        if (OpeningAttacks.intercept(level, attacker, target, source)) {
            return true;
        }
        long now = level.getGameTime();
        Encounter encounter =
                EncounterManager.encounterContaining(level, attacker.getUUID()).orElse(null);
        if (encounter == null
                || !encounter.contains(target.getUUID())
                || !encounter.joinedBefore(attacker.getUUID(), now)
                || !encounter.joinedBefore(target.getUUID(), now)) {
            return false;
        }
        RangedAttacks.land(level, encounter, attacker, target, source);
        return true;
    }

    /** Lets the freeze hold the acting mob, or the acting pair, in place once the mover's budget is gone. */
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
        String key =
                switch (status) {
                    case NOT_YOUR_TURN -> "initiative.action.not_your_turn";
                    case NO_ACTION -> "initiative.action.no_action";
                    case INVALID_TARGET -> "initiative.action.invalid_target";
                    case TOTAL_COVER -> "initiative.action.total_cover";
                    case WAITING -> "initiative.action.waiting";
                    default -> null;
                };
        if (key != null) {
            player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        }
    }
}
