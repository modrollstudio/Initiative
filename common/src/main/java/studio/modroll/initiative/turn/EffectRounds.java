package studio.modroll.initiative.turn;

import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

/** A fight participant's effects, held between its turns and passed a round at once as each starts. */
public final class EffectRounds {

    private static LivingEntity passing;
    private static boolean landing;

    private EffectRounds() {}

    /** The effect tick's question, asked for every entity with an effect, every tick. */
    public static boolean holds(LivingEntity entity) {
        if (entity == passing || !(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        TurnConfig turns = InitiativeConfig.turns();
        return turns.enabled()
                && turns.effectsInRounds()
                && EncounterManager.encounterContaining(level, entity.getUUID()).isPresent();
    }

    public static boolean lands(boolean atItsRate) {
        if (passing == null) {
            return atItsRate;
        }
        if (landing) {
            passing.invulnerableTime = 0;
        }
        return landing;
    }

    static void startTurn(ServerLevel level, Encounter encounter, LivingEntity entity) {
        TurnConfig turns = InitiativeConfig.turns();
        if (!turns.effectsInRounds()) {
            return;
        }
        passRound(entity, turns.effectRoundTicks());
        encounter.turnOrder().mountOf(entity.getUUID()).ifPresent(mount -> {
            if (level.getEntity(mount) instanceof LivingEntity living) {
                passRound(living, turns.effectRoundTicks());
            }
        });
    }

    /** A landing clears the hurt cooldown so one effect can't swallow another's; the old one is put back after. */
    private static void passRound(LivingEntity entity, int ticks) {
        if (!(entity instanceof EffectTicker ticker)
                || entity.getActiveEffects().isEmpty()) {
            return;
        }
        int cooldown = entity.invulnerableTime;
        passing = entity;
        try {
            for (int tick = 0; tick < ticks; tick++) {
                landing = tick == 0;
                ticker.initiative$tickEffects();
            }
        } finally {
            passing = null;
            entity.invulnerableTime = cooldown;
        }
        if (entity instanceof ServerPlayer player) {
            for (MobEffectInstance effect : player.getActiveEffects()) {
                player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect, false));
            }
        }
    }
}
