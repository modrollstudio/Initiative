package studio.modroll.initiative.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.modroll.initiative.turn.EffectRounds;

/** Keeps a fight participant's effects to its turns ({@link EffectRounds}). */
@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void initiative$holdBetweenTurns(
            LivingEntity entity, Runnable onUpdate, CallbackInfoReturnable<Boolean> cir) {
        if (EffectRounds.holds(entity)) {
            cir.setReturnValue(true);
        }
    }

    @WrapOperation(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/effect/MobEffect;shouldApplyEffectTickThisTick(II)Z"))
    private boolean initiative$landOnceARound(
            MobEffect effect, int duration, int amplifier, Operation<Boolean> original) {
        return EffectRounds.lands(original.call(effect, duration, amplifier));
    }
}
