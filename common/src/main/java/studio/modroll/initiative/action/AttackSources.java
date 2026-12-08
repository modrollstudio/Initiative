package studio.modroll.initiative.action;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.LivingEntity;

public final class AttackSources {

    private static final int ONE_ATTACK = 1;
    private static final List<ToIntFunction<LivingEntity>> SOURCES = new CopyOnWriteArrayList<>();

    private AttackSources() {}

    public static void register(ToIntFunction<LivingEntity> source) {
        SOURCES.add(source);
    }

    static int perAction(LivingEntity creature) {
        return highest(SOURCES, creature);
    }

    static int highest(List<ToIntFunction<LivingEntity>> sources, LivingEntity creature) {
        int attacks = ONE_ATTACK;
        for (ToIntFunction<LivingEntity> source : sources) {
            attacks = Math.max(attacks, source.applyAsInt(creature));
        }
        return attacks;
    }
}
