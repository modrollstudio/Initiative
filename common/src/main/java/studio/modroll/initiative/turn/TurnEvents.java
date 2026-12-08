package studio.modroll.initiative.turn;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.encounter.Encounter;

public final class TurnEvents {

    private static final List<Consumer<LivingEntity>> STARTS = new CopyOnWriteArrayList<>();
    private static final List<Consumer<LivingEntity>> ENDS = new CopyOnWriteArrayList<>();

    private TurnEvents() {}

    public static void onStart(Consumer<LivingEntity> listener) {
        STARTS.add(listener);
    }

    public static void onEnd(Consumer<LivingEntity> listener) {
        ENDS.add(listener);
    }

    public static void reconcile(ServerLevel level, Encounter encounter) {
        Optional<UUID> current = encounter.turnOrder().currentTurn();
        int round = encounter.turnOrder().round();
        boolean alreadyStarted = current.equals(encounter.startedTurn()) && round == encounter.startedRound();
        if (alreadyStarted) {
            return;
        }
        endStartedTurn(level, encounter);
        encounter.startTurn(current, round);
        if (current.map(level::getEntity).orElse(null) instanceof LivingEntity entity) {
            EffectRounds.startTurn(level, encounter, entity);
        }
        announce(STARTS, level, current);
    }

    public static void endStartedTurn(ServerLevel level, Encounter encounter) {
        Optional<UUID> started = encounter.startedTurn();
        encounter.clearStartedTurn();
        announce(ENDS, level, started);
    }

    private static void announce(
            List<Consumer<LivingEntity>> listeners, ServerLevel level, Optional<UUID> participant) {
        if (!(participant.map(level::getEntity).orElse(null) instanceof LivingEntity entity)) {
            return;
        }
        for (Consumer<LivingEntity> listener : listeners) {
            try {
                listener.accept(entity);
            } catch (RuntimeException e) {
                Initiative.LOG.error("A turn listener failed on {}", entity, e);
            }
        }
    }
}
