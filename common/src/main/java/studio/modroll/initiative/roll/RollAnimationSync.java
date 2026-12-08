package studio.modroll.initiative.roll;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class RollAnimationSync {

    public interface Sender {
        void send(Player player, RollAnimation animation);
    }

    private static Sender sender = (player, animation) -> {};
    private static Sender senderOverride;

    private RollAnimationSync() {}

    public static void setSender(Sender networkSender) {
        sender = networkSender;
    }

    public static void overrideSenderForTesting(Sender override) {
        senderOverride = override;
    }

    public static void clearSenderOverrideForTesting() {
        senderOverride = null;
    }

    public static void play(LivingEntity roller, RollAnimation animation) {
        play(roller, roller, animation);
    }

    public static void play(LivingEntity roller, LivingEntity opposing, RollAnimation animation) {
        if (!InitiativeConfig.rollAnimation().enabled()) {
            return;
        }
        Optional<Encounter> sharedWith = InitiativeConfig.rollAnimation().sharedVisibility()
                ? encounterAround(roller, opposing)
                : Optional.empty();
        if (sharedWith.isPresent()) {
            sendToEncounter((ServerLevel) roller.level(), sharedWith.get(), animation);
            return;
        }
        watcher(roller, opposing).ifPresent(watcher -> activeSender().send(watcher, animation));
    }

    private static Optional<Encounter> encounterAround(LivingEntity roller, LivingEntity opposing) {
        if (!(roller.level() instanceof ServerLevel level)) {
            return Optional.empty();
        }
        return EncounterManager.encounterContaining(level, roller.getUUID())
                .or(() -> opposing == null
                        ? Optional.empty()
                        : EncounterManager.encounterContaining(level, opposing.getUUID()));
    }

    private static void sendToEncounter(ServerLevel level, Encounter encounter, RollAnimation animation) {
        for (UUID participant : encounter.participants()) {
            if (level.getEntity(participant) instanceof Player player) {
                activeSender().send(player, animation);
            }
        }
    }

    private static Optional<Player> watcher(LivingEntity roller, LivingEntity opposing) {
        if (roller instanceof Player player) {
            return Optional.of(player);
        }
        return opposing instanceof Player player ? Optional.of(player) : Optional.empty();
    }

    private static Sender activeSender() {
        return senderOverride != null ? senderOverride : sender;
    }
}
