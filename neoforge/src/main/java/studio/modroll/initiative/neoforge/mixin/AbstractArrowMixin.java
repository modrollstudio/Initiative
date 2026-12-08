package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.action.StruckArrow;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin implements StruckArrow {

    @Unique
    private Entity initiative$targetToIgnite;

    @Shadow
    protected abstract void doKnockback(LivingEntity target, DamageSource source);

    @Shadow
    protected abstract void doPostHurtEffects(LivingEntity target);

    @Override
    public void initiative$struck(LivingEntity target, DamageSource source) {
        doKnockback(target, source);
        doPostHurtEffects(target);
        if (((AbstractArrow) (Object) this).isOnFire()) {
            initiative$targetToIgnite = target;
        }
    }

    @Inject(
            method = "onHitEntity",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;setRemainingFireTicks(I)V",
                            shift = At.Shift.AFTER))
    private void initiative$igniteAfterVanillaResetsFire(EntityHitResult hit, CallbackInfo ci) {
        if (initiative$targetToIgnite != null && initiative$targetToIgnite == hit.getEntity()) {
            hit.getEntity().igniteForSeconds(5.0F);
        }
        initiative$targetToIgnite = null;
    }
}
