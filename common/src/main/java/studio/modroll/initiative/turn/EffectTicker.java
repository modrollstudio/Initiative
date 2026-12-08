package studio.modroll.initiative.turn;

/** {@code LivingEntity.tickEffects} is protected, so each loader's living entity mixin exposes it. */
public interface EffectTicker {

    void initiative$tickEffects();
}
