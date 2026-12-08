package studio.modroll.initiative.action;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public interface StruckArrow {

    void initiative$struck(LivingEntity target, DamageSource source);
}
