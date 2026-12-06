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

/** The turns of a fight, for mods whose actions take time to land. */
public final class Turns {

    private Turns() {}

    /**
     * Tells {@code listener} whose turn starts, as a fight's turn passes to it and before it acts: for what lasts some
     * rounds, or happens at the start of a turn. A listener that throws is logged and skipped. Register during mod
     * construction. Since 0.3.3.
     */
    public static void onTurnStart(Consumer<LivingEntity> listener) {
        TurnEvents.onStart(listener);
    }

    /** Tells {@code listener} whose turn ended: it passed to the next participant, or the fight is over. Since 0.3.3. */
    public static void onTurnEnd(Consumer<LivingEntity> listener) {
        TurnEvents.onEnd(listener);
    }

    /**
     * Asks {@code actions} as each of a participant's turns starts which actions it may take with one extra action that
     * turn, as a haste spell grants: once its own action is spent, the extra one takes any action listed, and an Attack
     * with it makes one attack. Empty for none. Several listeners' actions add up. Register during mod construction.
     * Since 0.3.5.
     */
    public static void extraAction(Function<LivingEntity, Set<ResourceLocation>> actions) {
        TurnRules.onExtraAction(actions);
    }

    /**
     * Asks {@code slowed} whether a participant is slowed, as a slowing spell makes it: as each of its turns starts,
     * for an action or a bonus action that turn, not both, and one attack with the Attack action; and whenever a
     * reaction comes up, for none. Register during mod construction. Since 0.3.5.
     */
    public static void slowed(Predicate<LivingEntity> slowed) {
        TurnRules.onSlowed(slowed);
    }

    /**
     * Holds the fight {@code participant} is in until {@code landed} answers true, so a hit on its way, such as a
     * spell's bolt, lands before the fight goes on: the turn neither ends (End Turn, the auto end, the timeout) nor
     * moves to the next participant, and every action but a reaction waits, refused with {@link
     * ActionStatus#WAITING}. Movement goes on. {@code landed} is asked every tick, so it must turn true soon, also
     * when the hit is dropped. Does nothing when {@code participant} is in no fight. Since 0.3.2.
     */
    public static void holdUntil(LivingEntity participant, BooleanSupplier landed) {
        if (participant.level() instanceof ServerLevel level) {
            EncounterManager.encounterContaining(level, participant.getUUID())
                    .ifPresent(encounter -> encounter.hold(landed));
        }
    }
}
