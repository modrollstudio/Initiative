package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.Util;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.roll.RollReadoutHold;

@Mixin(Gui.class)
public abstract class OverlayMessageMixin {

    @Inject(
            method = "setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V",
            at = @At("HEAD"),
            cancellable = true)
    private void initiative$holdWhileRolling(Component message, boolean animateColor, CallbackInfo ci) {
        if (RollReadoutHold.hold(message, Util.getMillis(), InitiativeConfig.rollAnimation())) {
            ci.cancel();
        }
    }
}
