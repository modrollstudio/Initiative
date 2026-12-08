package studio.modroll.initiative.neoforge.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.initiative.turn.AiFreeze;

/** A witch drinks in its own {@code aiStep}, outside the AI step the freeze holds. */
@Mixin(Witch.class)
public abstract class WitchMixin extends Raider {

    protected WitchMixin(EntityType<? extends Raider> type, Level level) {
        super(type, level);
    }

    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
    private void initiative$drinkNothingWhileFrozen(CallbackInfo ci) {
        if (AiFreeze.pauses(this)) {
            super.aiStep();
            ci.cancel();
        }
    }
}
