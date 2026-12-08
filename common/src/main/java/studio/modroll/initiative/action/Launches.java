package studio.modroll.initiative.action;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Launches {

    private static final Set<UUID> FLYING = ConcurrentHashMap.newKeySet();

    private Launches() {}

    static void launch(LivingEntity target, Vec3 motion) {
        target.setDeltaMovement(motion);
        target.setOnGround(false);
        target.hurtMarked = true;
        FLYING.add(target.getUUID());
    }

    public static boolean inFlight(LivingEntity entity) {
        if (!FLYING.contains(entity.getUUID())) {
            return false;
        }
        if (!entity.isAlive() || entity.onGround() || entity.isInLiquid() || entity.isPassenger()) {
            FLYING.remove(entity.getUUID());
        }
        return true;
    }

    public static void forget(UUID entity) {
        FLYING.remove(entity);
    }

    public static void clear() {
        FLYING.clear();
    }
}
