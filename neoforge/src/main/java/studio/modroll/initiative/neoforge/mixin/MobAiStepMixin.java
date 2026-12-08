package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.turn.AiFreeze;

@Mixin(Mob.class)
public abstract class MobAiStepMixin {

    @Inject(method = "serverAiStep()V", at = @At("HEAD"), cancellable = true)
    private void initiative$holdWhileFrozen(CallbackInfo ci) {
        if (AiFreeze.holdIfFrozen((Mob) (Object) this)) {
            ci.cancel();
        }
    }
}
