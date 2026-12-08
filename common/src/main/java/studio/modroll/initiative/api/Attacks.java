package studio.modroll.initiative.api;

import java.util.function.ToIntFunction;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.action.AttackSources;

public final class Attacks {

    private Attacks() {}

    public static void register(ToIntFunction<LivingEntity> source) {
        AttackSources.register(source);
    }
}
