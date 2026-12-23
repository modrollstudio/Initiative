package studio.modroll.initiative.encounter;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import studio.modroll.initiative.config.InitiativeConfig;

/** Mobs that fight for a player: tamed ones, and those another mod names an owner for. */
public final class Allies {

    private static final List<Function<Mob, Optional<UUID>>> OWNERS = new CopyOnWriteArrayList<>();

    private Allies() {}

    public static void onOwner(Function<Mob, Optional<UUID>> owner) {
        OWNERS.add(owner);
    }

    /** The player in {@code encounter} that {@code entity} fights for. */
    static Optional<UUID> ownerIn(Encounter encounter, LivingEntity entity) {
        if (!(entity instanceof Mob mob) || !InitiativeConfig.encounters().alliesJoin()) {
            return Optional.empty();
        }
        return ownerOf(mob)
                .filter(owner -> encounter.contains(owner)
                        && encounter.side(owner) == Encounter.Side.PLAYER
                        && !encounter.isAlly(owner));
    }

    private static Optional<UUID> ownerOf(Mob mob) {
        if (mob instanceof OwnableEntity owned && owned.getOwnerUUID() != null) {
            return Optional.of(owned.getOwnerUUID());
        }
        return OWNERS.stream().flatMap(owner -> owner.apply(mob).stream()).findFirst();
    }

    /** A pet that isn't after anybody in the fight, such as a cat or a sitting wolf, stays out of it. */
    static boolean joins(Encounter encounter, LivingEntity entity) {
        return entity instanceof Mob mob
                && mob.getTarget() != null
                && mob.getTarget().isAlive()
                && encounter.isHostile(mob.getTarget().getUUID())
                && ownerIn(encounter, mob).isPresent();
    }
}
