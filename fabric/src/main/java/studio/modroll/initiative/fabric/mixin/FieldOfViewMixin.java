package studio.modroll.initiative.fabric.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.modroll.initiative.turn.OffTurnRestriction;

@Mixin(AbstractClientPlayer.class)
public abstract class FieldOfViewMixin {

    @Inject(method = "getFieldOfViewModifier()F", at = @At("HEAD"), cancellable = true)
    private void initiative$keepTheViewWhileHeld(CallbackInfoReturnable<Float> cir) {
        if (OffTurnRestriction.isRooted((AbstractClientPlayer) (Object) this)) {
            cir.setReturnValue(OffTurnRestriction.UNCHANGED_FIELD_OF_VIEW);
        }
    }
}
