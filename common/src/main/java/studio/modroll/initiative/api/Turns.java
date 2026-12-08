package studio.modroll.initiative.api;

import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.action.TurnRules;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.TurnEvents;

public final class Turns {

    private Turns() {}

    public static void onTurnStart(Consumer<LivingEntity> listener) {
        TurnEvents.onStart(listener);
    }

    public static void onTurnEnd(Consumer<LivingEntity> listener) {
        TurnEvents.onEnd(listener);
    }

    public static void extraAction(Function<LivingEntity, Set<ResourceLocation>> actions) {
        TurnRules.onExtraAction(actions);
    }

    public static void slowed(Predicate<LivingEntity> slowed) {
        TurnRules.onSlowed(slowed);
    }

    public static void holdUntil(LivingEntity participant, BooleanSupplier released) {
        if (participant.level() instanceof ServerLevel level) {
            EncounterManager.encounterContaining(level, participant.getUUID())
                    .ifPresent(encounter -> encounter.holdTurnsUntil(released));
        }
    }
}
