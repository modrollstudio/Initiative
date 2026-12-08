package studio.modroll.initiative.turn;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.config.TurnConfig;

public final class AiFreeze {

    public static final TagKey<EntityType<?>> NO_FREEZE = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "no_freeze"));

    private static final Set<UUID> FROZEN = ConcurrentHashMap.newKeySet();

    private AiFreeze() {}

    public static void freeze(UUID participant) {
        FROZEN.add(participant);
    }

    public static void thaw(UUID participant) {
        FROZEN.remove(participant);
    }

    public static boolean isFrozen(UUID participant) {
        return FROZEN.contains(participant);
    }

    public static Set<UUID> frozenUuids() {
        return Set.copyOf(FROZEN);
    }

    public static void clear() {
        FROZEN.clear();
    }

    public static boolean holdIfFrozen(Mob mob) {
        if (!FROZEN.contains(mob.getUUID())) {
            return false;
        }
        mob.getNavigation().stop();
        mob.setJumping(false);
        mob.xxa = 0;
        mob.yya = 0;
        mob.zza = 0;
        return true;
    }

    /** Vanilla uses items, a witch drinks and a creeper's fuse burns outside the AI step the freeze holds. */
    public static boolean pauses(LivingEntity entity) {
        return !FROZEN.isEmpty()
                && entity instanceof Mob
                && !entity.level().isClientSide
                && FROZEN.contains(entity.getUUID());
    }

    public static boolean freezes(Mob mob, TurnConfig turns) {
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        boolean exempt = mob.getType().is(NO_FREEZE) || turns.noFreezeTypes().contains(typeId);
        return !exempt;
    }
}
