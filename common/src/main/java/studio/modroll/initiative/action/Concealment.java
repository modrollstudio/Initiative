package studio.modroll.initiative.action;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class Concealment {

    private static final Set<UUID> CONCEALED = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, LostTrack> LOST = new ConcurrentHashMap<>();

    private record LostTrack(ResourceKey<Level> dimension, Vec3 center, int lastHurtMob, int lastHurtByMob) {}

    private Concealment() {}

    public static boolean isConcealed(UUID participant) {
        return CONCEALED.contains(participant) || LOST.containsKey(participant);
    }

    public static Set<UUID> concealedUuids() {
        return Set.copyOf(CONCEALED);
    }

    public static void conceal(UUID participant) {
        CONCEALED.add(participant);
    }

    public static void reveal(UUID participant) {
        CONCEALED.remove(participant);
    }

    public static void clear() {
        CONCEALED.clear();
        LOST.clear();
    }

    public static void forget(ServerLevel level) {
        LOST.values().removeIf(lost -> lost.dimension().equals(level.dimension()));
    }

    public static boolean suppressesTarget(LivingEntity target) {
        return target != null && suppressesTarget(target.getUUID());
    }

    public static boolean suppressesTarget(UUID target) {
        return (!CONCEALED.isEmpty() || !LOST.isEmpty()) && isConcealed(target) && active();
    }

    public static boolean hides(Encounter encounter, UUID participant) {
        return active() && encounter.flags().isHidden(participant);
    }

    public static boolean hiddenFromPlayers(Encounter encounter, UUID participant) {
        return encounter.side(participant) == Encounter.Side.HOSTILE && hides(encounter, participant);
    }

    public static boolean hidden(LivingEntity creature) {
        return creature.level() instanceof ServerLevel level
                && EncounterManager.encounterContaining(level, creature.getUUID())
                        .map(encounter -> hides(encounter, creature.getUUID()))
                        .orElse(false);
    }

    public static boolean everyPlayerHidden(Encounter encounter) {
        List<UUID> players = encounter.participants().stream()
                .filter(participant ->
                        encounter.side(participant) == Encounter.Side.PLAYER && !encounter.isAlly(participant))
                .toList();
        return !players.isEmpty() && players.stream().allMatch(player -> hides(encounter, player));
    }

    public static void loseTrack(ServerLevel level, Encounter encounter) {
        for (UUID participant : encounter.participants()) {
            if (encounter.side(participant) == Encounter.Side.PLAYER
                    && level.getEntity(participant) instanceof Player player) {
                LOST.put(
                        participant,
                        new LostTrack(
                                level.dimension(),
                                encounter.center(),
                                player.getLastHurtMobTimestamp(),
                                player.getLastHurtByMobTimestamp()));
            }
        }
        for (UUID participant : encounter.participants()) {
            if (level.getEntity(participant) instanceof Mob mob) {
                forgetLostPlayers(mob);
            }
        }
    }

    public static void reconcileLostTrack(ServerLevel level) {
        if (LOST.isEmpty()) {
            return;
        }
        double radius = InitiativeConfig.encounters().leaveRadius();
        boolean active = active();
        LOST.entrySet()
                .removeIf(entry -> entry.getValue().dimension().equals(level.dimension())
                        && (!active || !stillLost(level, entry.getKey(), entry.getValue(), radius)));
        for (LostTrack lost : LOST.values()) {
            if (lost.dimension().equals(level.dimension())) {
                AABB around = AABB.ofSize(lost.center(), radius * 2, radius * 2, radius * 2);
                level.getEntitiesOfClass(Mob.class, around).forEach(Concealment::forgetLostPlayers);
            }
        }
    }

    private static boolean stillLost(ServerLevel level, UUID id, LostTrack lost, double radius) {
        return level.getEntity(id) instanceof Player player
                && player.isAlive()
                && player.position().distanceToSqr(lost.center()) <= radius * radius
                && player.getLastHurtMobTimestamp() == lost.lastHurtMob()
                && player.getLastHurtByMobTimestamp() == lost.lastHurtByMob()
                && EncounterManager.encounterContaining(level, id).isEmpty();
    }

    private static void forgetLostPlayers(Mob mob) {
        dropConcealedTarget(mob);
        if (mob instanceof NeutralMob neutral
                && neutral.getPersistentAngerTarget() != null
                && LOST.containsKey(neutral.getPersistentAngerTarget())) {
            neutral.stopBeingAngry();
        }
    }

    public static void reconcile(ServerLevel level, Encounter encounter) {
        boolean active = active();
        for (UUID participant : encounter.participants()) {
            if (active && encounter.flags().isHidden(participant)) {
                conceal(participant);
            } else {
                reveal(participant);
            }
        }
        if (!active || !encounter.flags().anyHidden()) {
            return;
        }
        for (UUID participant : encounter.participants()) {
            if (level.getEntity(participant) instanceof Mob mob) {
                dropConcealedTarget(mob);
            }
        }
    }

    public static boolean anyPlayerHiding(Encounter encounter) {
        return active()
                && encounter.participants().stream()
                        .anyMatch(participant -> encounter.side(participant) == Encounter.Side.PLAYER
                                && encounter.flags().isHidden(participant));
    }

    public static boolean active() {
        ActionConfig actions = InitiativeConfig.actions();
        return actions.hide() && actions.hideSuppressesTargeting();
    }

    private static void dropConcealedTarget(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target != null && isConcealed(target.getUUID())) {
            mob.setTarget(null);
        }
        Brain<?> brain = mob.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                && brain.getMemory(MemoryModuleType.ATTACK_TARGET)
                        .filter(attacked -> isConcealed(attacked.getUUID()))
                        .isPresent()) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }
}
