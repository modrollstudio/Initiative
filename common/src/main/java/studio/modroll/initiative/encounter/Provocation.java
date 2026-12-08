package studio.modroll.initiative.encounter;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;

public final class Provocation {

    private static final Map<ServerLevel, Set<UUID>> PENDING = new ConcurrentHashMap<>();

    private Provocation() {}

    public static void mobTargeted(Mob mob, LivingEntity target) {
        if (!(target instanceof Player) || !isNeutral(mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        EncounterConfig config = InitiativeConfig.encounters();
        if (!config.enabled() || !config.triggerOnProvokedNeutral()) {
            return;
        }
        PENDING.computeIfAbsent(level, ignored -> ConcurrentHashMap.newKeySet()).add(mob.getUUID());
    }

    static Set<UUID> drainPending(ServerLevel level) {
        Set<UUID> pending = PENDING.remove(level);
        return pending == null ? Set.of() : pending;
    }

    static void forget(ServerLevel level) {
        PENDING.remove(level);
    }

    static void clear() {
        PENDING.clear();
    }

    static boolean isNeutral(Mob mob) {
        return !(mob instanceof Enemy);
    }

    public static boolean isUnclaimedNeutral(ServerLevel level, LivingEntity entity) {
        return entity instanceof Mob mob
                && isNeutral(mob)
                && EncounterManager.encounterContaining(level, mob.getUUID()).isEmpty();
    }

    static boolean isProvokedBy(Mob mob, Player player) {
        return player.equals(mob.getTarget()) || mob instanceof NeutralMob neutral && neutral.isAngryAt(player);
    }
}
