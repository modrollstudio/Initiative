package studio.modroll.initiative.fabric.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.action.Concealment;
import studio.modroll.initiative.encounter.Provocation;

@Mixin(Mob.class)
public abstract class MobTargetMixin {

    @Inject(method = "setTarget(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    private void initiative$refuseHiddenOrReportProvocation(LivingEntity target, CallbackInfo ci) {
        if (Concealment.suppressesTarget(target)) {
            ci.cancel();
            return;
        }
        Provocation.mobTargeted((Mob) (Object) this, target);
    }
}
