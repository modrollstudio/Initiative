package studio.modroll.initiative.fabric.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.modroll.initiative.action.RangedAttacks;

@Mixin(ServerLevel.class)
public abstract class ProjectileSpawnMixin {

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void initiative$gateProjectile(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!RangedAttacks.allowsProjectile((ServerLevel) (Object) this, entity)) {
            cir.setReturnValue(false);
        }
    }
}
