package studio.modroll.initiative.action;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class Grapples {

    private Grapples() {}

    public static boolean isGrappled(LivingEntity entity) {
        return entity.level() instanceof ServerLevel level
                && EncounterManager.encounterContaining(level, entity.getUUID())
                        .map(encounter -> encounter.flags().isGrappled(entity.getUUID()))
                        .orElse(false);
    }

    public static Optional<LivingEntity> grapplerOf(ServerLevel level, LivingEntity grappled) {
        return EncounterManager.encounterContaining(level, grappled.getUUID())
                .flatMap(encounter -> encounter.flags().grapplerOf(grappled.getUUID()))
                .map(level::getEntity)
                .filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast);
    }

    public static void hold(ServerLevel level, LivingEntity target, LivingEntity grappler) {
        EncounterManager.encounterContaining(level, target.getUUID())
                .ifPresent(encounter -> encounter.flags().setGrappled(target.getUUID(), grappler.getUUID()));
    }

    public static void release(ServerLevel level, LivingEntity target) {
        EncounterManager.encounterContaining(level, target.getUUID())
                .ifPresent(encounter -> encounter.flags().releaseGrapple(target.getUUID()));
    }

    static double movementBudgetFor(Encounter encounter, LivingEntity participant) {
        boolean heldInPlace =
                encounter.flags().isGrappled(participant.getUUID()) || Conditions.immobilized(participant);
        return heldInPlace ? 0.0 : MovementSpeed.fullBudget(participant);
    }

    public static void reconcile(ServerLevel level, Encounter encounter) {
        double breakDistance = InitiativeConfig.grapple().breakDistanceBlocks();
        for (Map.Entry<UUID, UUID> hold : encounter.flags().grapples().entrySet()) {
            if (holdBroken(level, encounter, hold.getKey(), hold.getValue(), breakDistance)) {
                encounter.flags().releaseGrapple(hold.getKey());
            }
        }
    }

    private static boolean holdBroken(
            ServerLevel level, Encounter encounter, UUID target, UUID grappler, double breakDistance) {
        if (!encounter.contains(grappler) || !encounter.contains(target)) {
            return true;
        }
        if (!(level.getEntity(grappler) instanceof LivingEntity holder) || !holder.isAlive()) {
            return true;
        }
        if (!(level.getEntity(target) instanceof LivingEntity held) || !held.isAlive()) {
            return true;
        }
        double dx = holder.getX() - held.getX();
        double dz = holder.getZ() - held.getZ();
        return dx * dx + dz * dz > breakDistance * breakDistance;
    }
}
