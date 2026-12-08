package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.turn.AiFreeze;
import studio.modroll.initiative.turn.EffectTicker;

/** Holds a frozen mob's item use, and exposes the effect tick a fight's rounds run by hand. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements EffectTicker {

    @Shadow
    protected abstract void tickEffects();

    @Override
    public void initiative$tickEffects() {
        tickEffects();
    }

    @Inject(method = "updatingUsingItem", at = @At("HEAD"), cancellable = true)
    private void initiative$useNothingWhileFrozen(CallbackInfo ci) {
        if (AiFreeze.pauses((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }
}
