package studio.modroll.initiative.encounter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import studio.modroll.critfall.api.AttackDelivery;
import studio.modroll.critfall.api.CombatSuppression;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.dice.RollDetail;
import studio.modroll.critfall.api.dice.RollResult;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.action.ActionEconomy;
import studio.modroll.initiative.action.Concealment;
import studio.modroll.initiative.action.CustomMobTurns;
import studio.modroll.initiative.action.Launches;
import studio.modroll.initiative.checks.ChecksBridge;
import studio.modroll.initiative.checks.ChecksIntegration;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.hud.TurnOrderSync;
import studio.modroll.initiative.roll.RollAnimation;
import studio.modroll.initiative.roll.RollAnimationSync;
import studio.modroll.initiative.turn.AiFreeze;
import studio.modroll.initiative.turn.InitiativeDerivation;
import studio.modroll.initiative.turn.InitiativeEntry;
import studio.modroll.initiative.turn.OffTurnRestriction;
import studio.modroll.initiative.turn.SkippedTurns;
import studio.modroll.initiative.turn.TurnEvents;
import studio.modroll.initiative.turn.TurnTimeout;
import studio.modroll.initiative.ui.ActionUiSync;

public final class EncounterManager {

    public static final TagKey<EntityType<?>> NEVER_JOINS = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "never_joins"));

    private static final Map<ServerLevel, List<Encounter>> ACTIVE = new HashMap<>();
    private static final int MARKER_INTERVAL_TICKS = 5;
    private static final double MARKER_HEIGHT_ABOVE_HEAD = 0.4;
    private static final int MARKER_PARTICLE_COUNT = 2;
    private static final double MARKER_SPREAD_SIDEWAYS = 0.2;
    private static final double MARKER_SPREAD_UP = 0.1;
    private static final double MARKER_PARTICLE_SPEED = 0.0;

    private EncounterManager() {}

    public static void onCombat(LivingEntity attacker, LivingEntity victim, AttackDelivery delivery) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        EncounterConfig config = InitiativeConfig.encounters();
        if (!config.enabled()) {
            return;
        }
        if (attacker == victim) {
            return;
        }
        boolean playerAttacking = attacker instanceof Player;
        boolean playerAttacked = victim instanceof Player;
        if (playerAttacking == playerAttacked) {
            return;
        }
        if (playerAttacking && !config.triggerOnPlayerAttacking()) {
            return;
        }
        if (playerAttacked && !config.triggerOnPlayerAttacked()) {
            return;
        }
        LivingEntity hostile = playerAttacking ? victim : attacker;
        Player player = (Player) (playerAttacking ? attacker : victim);
        Encounter existing = encounterContaining(level, attacker.getUUID())
                .or(() -> encounterContaining(level, victim.getUUID()))
                .orElse(null);
        boolean hostileAlreadyFighting = existing != null && existing.contains(hostile.getUUID());
        boolean fightOn = hostileAlreadyFighting || startsFight(hostile, player, config);
        if (!fightOn || !hostile.isAlive() || !attacker.isAlive()) {
            return;
        }
        if (existing != null) {
            boolean attackedIntoRunningFight = !existing.contains(attacker.getUUID())
                    && existing.joinedBefore(victim.getUUID(), level.getGameTime());
            if (attackedIntoRunningFight) {
                joinHavingActed(level, existing, attacker);
            } else {
                join(level, existing, attacker);
            }
            join(level, existing, victim);
            noteAggression(existing, attacker, victim, delivery, attackedIntoRunningFight);
            return;
        }
        Encounter encounter = startEncounter(level, victim);
        join(level, encounter, attacker);
        join(level, encounter, victim);
        noteAggression(encounter, attacker, victim, delivery, false);
        if (!encounter.isWithin(attacker.position(), config.leaveRadius())) {
            noteFormedFromAfar(encounter, attacker, victim);
        }
        pullInRadius(level, encounter, config.triggerRadius());
    }

    /**
     * Left to the leave radius, the far attacker of a fight's opening attack would be swept out the next tick, and the
     * mob coming at it partway there. Both are held as attackers who fought their way in.
     */
    private static void noteFormedFromAfar(Encounter encounter, LivingEntity attacker, LivingEntity victim) {
        if (encounter.contains(attacker.getUUID()) && encounter.contains(victim.getUUID())) {
            encounter.markAggressor(attacker.getUUID());
            encounter.markAggressor(victim.getUUID());
        }
    }

    private static void noteAggression(
            Encounter encounter,
            LivingEntity attacker,
            LivingEntity victim,
            AttackDelivery delivery,
            boolean attackedIntoRunningFight) {
        if (!encounter.contains(attacker.getUUID()) || !encounter.contains(victim.getUUID())) {
            return;
        }
        boolean hostileShootingIn = isRanged(delivery) && encounter.side(attacker.getUUID()) == Encounter.Side.HOSTILE;
        if (attackedIntoRunningFight || hostileShootingIn) {
            encounter.markAggressor(attacker.getUUID());
        }
    }

    private static boolean isRanged(AttackDelivery delivery) {
        return delivery == AttackDelivery.PROJECTILE || delivery == AttackDelivery.THROWN;
    }

    private static boolean startsFight(LivingEntity hostile, Player player, EncounterConfig config) {
        if (neverJoins(hostile)) {
            return false;
        }
        boolean provokedNeutral = config.triggerOnProvokedNeutral()
                && hostile instanceof Mob mob
                && Provocation.isProvokedBy(mob, player);
        return hostile instanceof Enemy || provokedNeutral;
    }

    /** A mob that can neither act nor be hurt, as one posing in another mod's scene, would keep a fight going for good. */
    private static boolean neverJoins(LivingEntity entity) {
        boolean isPosing = entity instanceof Mob mob && mob.isNoAi() && mob.isInvulnerable();
        return isPosing || entity.getType().is(NEVER_JOINS);
    }

    public static boolean ambush(Mob mob, Player target) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        EncounterConfig config = InitiativeConfig.encounters();
        if (!config.enabled()
                || !InitiativeConfig.turns().enabled()
                || !mob.isAlive()
                || neverJoins(mob)
                || encounterContaining(level, mob.getUUID()).isPresent()
                || target.isSpectator()
                || target.isCreative()) {
            return false;
        }
        Encounter existing = encounterContaining(level, target.getUUID()).orElse(null);
        Encounter encounter = existing != null ? existing : startEncounter(level, target);
        Optional<Mob> ambusher = Optional.of(mob);
        join(level, encounter, mob, ambusher);
        if (existing == null) {
            join(level, encounter, target, ambusher);
            pullInRadius(level, encounter, config.triggerRadius(), ambusher);
        }
        return true;
    }

    private static Encounter startEncounter(ServerLevel level, Entity center) {
        Encounter encounter = new Encounter(center.position());
        ACTIVE.computeIfAbsent(level, l -> new ArrayList<>()).add(encounter);
        return encounter;
    }

    public static void playerDisconnected(ServerLevel level, UUID player) {
        encounterContaining(level, player).ifPresent(encounter -> removeParticipant(level, encounter, player));
    }

    public static void playerChangedDimension(ServerLevel from, UUID player) {
        playerDisconnected(from, player);
    }

    public static void tick(ServerLevel level) {
        EncounterConfig config = InitiativeConfig.encounters();
        if (!config.enabled()) {
            levelUnloaded(level);
            return;
        }
        if (config.triggerOnProvokedNeutral()) {
            formProvokedEncounters(level, config);
        } else {
            Provocation.forget(level);
        }
        Concealment.reconcileLostTrack(level);
        List<Encounter> encounters = ACTIVE.get(level);
        if (encounters == null) {
            return;
        }
        TurnConfig turns = InitiativeConfig.turns();
        Iterator<Encounter> iterator = encounters.iterator();
        while (iterator.hasNext()) {
            Encounter encounter = iterator.next();
            encounter.forgetOpeningAttacks();
            releaseInvalidMembers(level, encounter, config.leaveRadius());
            boolean lostTrack = config.endWhenAllHidden() && Concealment.everyPlayerHidden(encounter);
            if (lostTrack) {
                Concealment.loseTrack(level, encounter);
            }
            if (lostTrack || encounter.isOver()) {
                TurnEvents.endStartedTurn(level, encounter);
                TurnOrderSync.encounterEnding(level, encounter);
                ActionUiSync.encounterEnding(level, encounter);
                releaseAll(level, encounter);
                iterator.remove();
            } else {
                pullInRadius(level, encounter, config.triggerRadius());
                if (turns.enabled()) {
                    pairMounts(level, encounter, turns);
                    if (!encounter.held()) {
                        encounter.turnOrder().tick(TurnTimeout.forCurrentActor(level, encounter.turnOrder(), turns));
                    }
                    TurnEvents.reconcile(level, encounter);
                }
                ActionEconomy.tick(level, encounter);
                SkippedTurns.announce(level, encounter);
                applyFreeze(level, encounter, turns);
                markActingEntity(level, encounter, turns);
                Concealment.reconcile(level, encounter);
                OffTurnRestriction.reconcile(level, encounter, turns);
                TurnOrderSync.sync(level, encounter);
                ActionUiSync.sync(level, encounter);
            }
        }
        if (encounters.isEmpty()) {
            ACTIVE.remove(level);
        }
    }

    public static void levelUnloaded(ServerLevel level) {
        Provocation.forget(level);
        Concealment.forget(level);
        List<Encounter> encounters = ACTIVE.remove(level);
        if (encounters == null) {
            return;
        }
        encounters.forEach(encounter -> releaseAll(level, encounter));
    }

    public static void serverStopping() {
        ACTIVE.forEach((level, encounters) -> encounters.forEach(encounter -> releaseAll(level, encounter)));
        ACTIVE.clear();
        AiFreeze.clear();
        OffTurnRestriction.clear();
        Concealment.clear();
        Provocation.clear();
        Launches.clear();
    }

    public static List<Encounter> encounters(ServerLevel level) {
        return List.copyOf(ACTIVE.getOrDefault(level, List.of()));
    }

    public static Optional<Encounter> encounterContaining(ServerLevel level, UUID participant) {
        return ACTIVE.getOrDefault(level, List.of()).stream()
                .filter(encounter -> encounter.contains(participant))
                .findFirst();
    }

    private static void join(ServerLevel level, Encounter encounter, LivingEntity entity) {
        join(level, encounter, entity, Optional.empty());
    }

    private static void join(ServerLevel level, Encounter encounter, LivingEntity entity, Optional<Mob> ambusher) {
        Optional<UUID> owner = Allies.ownerIn(encounter, entity);
        if (owner.isPresent()) {
            joinAsAlly(level, encounter, entity, owner.get());
        } else {
            admit(level, encounter, entity, ambusher).ifPresent(encounter.turnOrder()::insert);
        }
    }

    private static void joinAsAlly(ServerLevel level, Encounter encounter, LivingEntity ally, UUID owner) {
        if (encounterContaining(level, ally.getUUID()).isPresent()) {
            return;
        }
        encounter.addAlly(ally.getUUID(), owner, level.getGameTime());
        RollService.suppress(ally);
        if (InitiativeConfig.turns().enabled()) {
            encounter.turnOrder().insertAfter(ally.getUUID(), owner);
        }
    }

    /** An ally that strikes into its owner's fight before it has joined joins instead, and the hit waits for its turn. */
    public static boolean allyJoinsInstead(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        Encounter encounter = encounterContaining(level, target.getUUID()).orElse(null);
        if (encounter == null
                || !encounter.isHostile(target.getUUID())
                || neverJoins(attacker)
                || encounterContaining(level, attacker.getUUID()).isPresent()) {
            return false;
        }
        Optional<UUID> owner = Allies.ownerIn(encounter, attacker);
        owner.ifPresent(id -> joinAsAlly(level, encounter, attacker, id));
        return owner.isPresent();
    }

    private static void joinHavingActed(ServerLevel level, Encounter encounter, LivingEntity attacker) {
        admit(level, encounter, attacker, Optional.empty()).ifPresent(entry -> {
            encounter.turnOrder().insertHavingActed(entry);
            encounter.markOpeningAttack(attacker.getUUID());
        });
    }

    private static Optional<InitiativeEntry> admit(
            ServerLevel level, Encounter encounter, LivingEntity entity, Optional<Mob> ambusher) {
        boolean alreadyFighting = encounter.contains(entity.getUUID())
                || encounterContaining(level, entity.getUUID()).isPresent();
        if (alreadyFighting) {
            return Optional.empty();
        }
        encounter.add(entity.getUUID(), sideOf(entity), entity.level().getGameTime());
        RollService.suppress(entity);
        boolean isTheAmbusher = ambusher.filter(entity::equals).isPresent();
        if (entity instanceof Mob mob && (isTheAmbusher || CustomMobTurns.joinsHidden(mob))) {
            joinHidden(encounter, mob);
        }
        TurnConfig turns = InitiativeConfig.turns();
        if (!turns.enabled()) {
            return Optional.empty();
        }
        return Optional.of(rollInitiative(entity, turns, surprised(encounter, entity, ambusher)));
    }

    private static Encounter.Side sideOf(LivingEntity entity) {
        return entity instanceof Player ? Encounter.Side.PLAYER : Encounter.Side.HOSTILE;
    }

    private static void joinHidden(Encounter encounter, Mob mob) {
        if (!Concealment.active()) {
            return;
        }
        if (!ChecksIntegration.active()) {
            encounter.flags().setHidden(mob.getUUID());
            return;
        }
        ChecksBridge.stealthCheck(mob)
                .ifPresent(stealth -> encounter.flags().setHidden(mob.getUUID(), stealth.total()));
    }

    private static boolean surprised(Encounter encounter, LivingEntity entity, Optional<Mob> ambusher) {
        if (ambusher.isEmpty() || !InitiativeConfig.encounters().surprise()) {
            return false;
        }
        UUID ambusherId = ambusher.get().getUUID();
        boolean onTheAmbushersSide = encounter.side(entity.getUUID()) == encounter.side(ambusherId);
        if (onTheAmbushersSide) {
            return false;
        }
        return Optional.ofNullable(encounter.flags().hiddenStealth().get(ambusherId))
                .filter(stealth -> ChecksIntegration.active())
                .map(stealth -> ChecksBridge.passivePerception(entity) < stealth)
                .orElse(true);
    }

    private static InitiativeEntry rollInitiative(LivingEntity entity, TurnConfig turns, boolean surprised) {
        int bonus = initiativeBonus(entity, turns);
        RollResult roll = RollService.roll(InitiativeDerivation.dice(surprised));
        RollAnimationSync.play(
                entity,
                RollAnimation.initiative(
                        RollDetail.of(InitiativeDerivation.mode(surprised), roll),
                        entity.getDisplayName().getString()));
        return new InitiativeEntry(entity.getUUID(), roll.total() + bonus, bonus);
    }

    private static int initiativeBonus(LivingEntity entity, TurnConfig turns) {
        if (ChecksIntegration.enabled()) {
            return ChecksBridge.dexterityModifier(entity);
        }
        return InitiativeDerivation.bonus(entity.getAttributeValue(Attributes.MOVEMENT_SPEED), turns);
    }

    private static void formProvokedEncounters(ServerLevel level, EncounterConfig config) {
        for (UUID provoked : Provocation.drainPending(level)) {
            if (!(level.getEntity(provoked) instanceof Mob mob)
                    || !mob.isAlive()
                    || neverJoins(mob)
                    || encounterContaining(level, provoked).isPresent()) {
                continue;
            }
            provokerNear(level, mob, config.triggerRadius())
                    .ifPresent(player -> beginOrJoin(level, config, mob, player));
        }
    }

    private static Optional<Player> provokerNear(ServerLevel level, Mob mob, double radius) {
        AABB box = mob.getBoundingBox().inflate(radius);
        return level
                .getEntitiesOfClass(
                        Player.class,
                        box,
                        player -> player.isAlive()
                                && mob.distanceToSqr(player) <= radius * radius
                                && Provocation.isProvokedBy(mob, player))
                .stream()
                .findFirst();
    }

    private static void beginOrJoin(ServerLevel level, EncounterConfig config, Mob mob, Player player) {
        Encounter existing = encounterContaining(level, player.getUUID()).orElse(null);
        if (existing != null) {
            if (existing.isWithin(mob.position(), config.triggerRadius())) {
                join(level, existing, mob);
            }
            return;
        }
        Encounter encounter = startEncounter(level, mob);
        join(level, encounter, player);
        join(level, encounter, mob);
        pullInRadius(level, encounter, config.triggerRadius());
    }

    private static void pullInRadius(ServerLevel level, Encounter encounter, double radius) {
        pullInRadius(level, encounter, radius, Optional.empty());
    }

    private static void pullInRadius(ServerLevel level, Encounter encounter, double radius, Optional<Mob> ambusher) {
        AABB box = AABB.ofSize(encounter.center(), radius * 2, radius * 2, radius * 2);
        for (LivingEntity entity : level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                entity -> entity.isAlive()
                        && encounter.isWithin(entity.position(), radius)
                        && belongsInFight(level, encounter, entity)
                        && encounterContaining(level, entity.getUUID()).isEmpty())) {
            join(level, encounter, entity, ambusher);
        }
    }

    private static boolean belongsInFight(ServerLevel level, Encounter encounter, LivingEntity entity) {
        if (neverJoins(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            return InitiativeConfig.encounters().pullNearbyPlayers()
                    && !player.isSpectator()
                    && !player.isCreative()
                    && seesTheFight(level, encounter, player);
        }
        if (Allies.ownerIn(encounter, entity).isPresent()) {
            return Allies.joins(encounter, entity);
        }
        boolean hostileThatSeesIt = entity instanceof Enemy && seesTheFight(level, encounter, entity);
        boolean provokedNeutral = InitiativeConfig.encounters().triggerOnProvokedNeutral()
                && entity instanceof Mob mob
                && isProvokedByAPlayerHere(level, encounter, mob);
        return hostileThatSeesIt || provokedNeutral;
    }

    private static boolean seesTheFight(ServerLevel level, Encounter encounter, LivingEntity entity) {
        if (!InitiativeConfig.encounters().requireLineOfSight()) {
            return true;
        }
        for (UUID participant : encounter.participants()) {
            Entity seen = level.getEntity(participant);
            if (seen != null && entity.hasLineOfSight(seen)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isProvokedByAPlayerHere(ServerLevel level, Encounter encounter, Mob mob) {
        for (UUID participant : encounter.participants()) {
            if (encounter.side(participant) == Encounter.Side.PLAYER
                    && level.getEntity(participant) instanceof Player player
                    && Provocation.isProvokedBy(mob, player)) {
                return true;
            }
        }
        return false;
    }

    private static void releaseInvalidMembers(ServerLevel level, Encounter encounter, double leaveRadius) {
        for (UUID participant : encounter.participants()) {
            if (!stillBelongs(level, encounter, level.getEntity(participant), leaveRadius)) {
                removeParticipant(level, encounter, participant);
            }
        }
    }

    private static boolean stillBelongs(ServerLevel level, Encounter encounter, Entity entity, double leaveRadius) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }
        if (encounter.isAlly(entity.getUUID())) {
            return encounter.isWithin(entity.position(), leaveRadius)
                    && Allies.ownerIn(encounter, (LivingEntity) entity).isPresent();
        }
        boolean inTheFight =
                encounter.isWithin(entity.position(), leaveRadius) || stillAttackingTheFight(level, encounter, entity);
        return inTheFight && stillHostile(level, encounter, entity);
    }

    private static boolean stillAttackingTheFight(ServerLevel level, Encounter encounter, Entity entity) {
        if (!InitiativeConfig.encounters().holdRangedAttackers() || !encounter.isAggressor(entity.getUUID())) {
            return false;
        }
        if (entity instanceof Mob mob) {
            return Concealment.anyPlayerHiding(encounter) || isProvokedByAPlayerHere(level, encounter, mob);
        }
        return entity instanceof Player player && hostileWithinRange(level, encounter, player);
    }

    private static boolean hostileWithinRange(ServerLevel level, Encounter encounter, Player player) {
        double range = InitiativeConfig.actions().rangedLongRangeBlocks();
        for (UUID participant : encounter.participants()) {
            if (encounter.side(participant) == Encounter.Side.HOSTILE
                    && level.getEntity(participant) instanceof LivingEntity hostile
                    && hostile.isAlive()
                    && hostile.distanceToSqr(player) <= range * range) {
                return true;
            }
        }
        return false;
    }

    private static boolean stillHostile(ServerLevel level, Encounter encounter, Entity entity) {
        if (!InitiativeConfig.encounters().triggerOnProvokedNeutral()
                || !(entity instanceof Mob mob)
                || !Provocation.isNeutral(mob)) {
            return true;
        }
        return Concealment.anyPlayerHiding(encounter) || isProvokedByAPlayerHere(level, encounter, mob);
    }

    private static void removeParticipant(ServerLevel level, Encounter encounter, UUID participant) {
        releaseHolds(level, participant);
        TurnOrderSync.participantRemoved(level, encounter, participant);
        ActionUiSync.participantRemoved(level, encounter, participant);
        encounter.remove(participant);
    }

    private static void releaseAll(ServerLevel level, Encounter encounter) {
        for (UUID participant : encounter.participants()) {
            releaseHolds(level, participant);
            encounter.remove(participant);
        }
    }

    private static void releaseHolds(ServerLevel level, UUID participant) {
        CombatSuppression.release(participant);
        AiFreeze.thaw(participant);
        OffTurnRestriction.release(level, participant);
        Concealment.reveal(participant);
        Launches.forget(participant);
    }

    private static void pairMounts(ServerLevel level, Encounter encounter, TurnConfig turns) {
        for (UUID participant : encounter.participants()) {
            if (turns.mountsActWithRiders()
                    && level.getEntity(participant) instanceof Mob mount
                    && mount.getControllingPassenger() instanceof Mob rider
                    && encounter.contains(rider.getUUID())) {
                encounter.turnOrder().follow(participant, rider.getUUID());
            } else {
                encounter.turnOrder().stopFollowing(participant);
            }
        }
    }

    private static void applyFreeze(ServerLevel level, Encounter encounter, TurnConfig turns) {
        boolean freezeActive = turns.enabled() && turns.freezeEnabled();
        for (UUID participant : encounter.participants()) {
            if (freezeActive && staysFrozen(level, encounter, participant, turns)) {
                AiFreeze.freeze(participant);
            } else {
                AiFreeze.thaw(participant);
            }
        }
    }

    private static boolean staysFrozen(ServerLevel level, Encounter encounter, UUID participant, TurnConfig turns) {
        boolean mayMove =
                encounter.turnOrder().isActing(participant) && !ActionEconomy.actingMovementExhausted(level, encounter);
        return !mayMove && level.getEntity(participant) instanceof Mob mob && AiFreeze.freezes(mob, turns);
    }

    private static void markActingEntity(ServerLevel level, Encounter encounter, TurnConfig turns) {
        if (!turns.enabled() || !turns.actingMarkerEnabled() || level.getGameTime() % MARKER_INTERVAL_TICKS != 0) {
            return;
        }
        encounter
                .turnOrder()
                .currentTurn()
                .filter(acting -> !Concealment.hiddenFromPlayers(encounter, acting))
                .map(level::getEntity)
                .ifPresent(acting -> level.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        acting.getX(),
                        acting.getY() + acting.getBbHeight() + MARKER_HEIGHT_ABOVE_HEAD,
                        acting.getZ(),
                        MARKER_PARTICLE_COUNT,
                        MARKER_SPREAD_SIDEWAYS,
                        MARKER_SPREAD_UP,
                        MARKER_SPREAD_SIDEWAYS,
                        MARKER_PARTICLE_SPEED));
    }
}
