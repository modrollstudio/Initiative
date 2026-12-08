package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.turn.AiFreeze;

/** A creeper's fuse burns in its own {@code tick}, outside the AI step the freeze holds. */
@Mixin(Creeper.class)
public abstract class CreeperMixin extends Monster {

    @Unique
    private int initiative$heldSwellDir;

    @Shadow
    public abstract int getSwellDir();

    @Shadow
    public abstract void setSwellDir(int direction);

    protected CreeperMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    /** Clients burn the fuse themselves from the synced direction, so it is set to 0 while held and put back after. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void initiative$holdFuseWhileFrozen(CallbackInfo ci) {
        if (AiFreeze.pauses(this)) {
            if (getSwellDir() != 0) {
                initiative$heldSwellDir = getSwellDir();
                setSwellDir(0);
            }
            super.tick();
            ci.cancel();
        } else if (initiative$heldSwellDir != 0) {
            setSwellDir(initiative$heldSwellDir);
            initiative$heldSwellDir = 0;
        }
    }
}
