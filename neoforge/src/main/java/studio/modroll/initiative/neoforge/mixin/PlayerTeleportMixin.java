package studio.modroll.initiative.neoforge.mixin;

import java.util.Set;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.action.Teleports;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlayerTeleportMixin {

    @Inject(method = "teleport(DDDFFLjava/util/Set;)V", at = @At("HEAD"), cancellable = true)
    private void initiative$gateTeleport(
            double x, double y, double z, float yRot, float xRot, Set<RelativeMovement> relative, CallbackInfo ci) {
        if (Teleports.refuses(((ServerGamePacketListenerImpl) (Object) this).player, x, z)) {
            ci.cancel();
        }
    }
}
