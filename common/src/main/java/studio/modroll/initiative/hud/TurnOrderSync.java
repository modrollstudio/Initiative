package studio.modroll.initiative.hud;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.Participants;

public final class TurnOrderSync {

    public interface Sender {
        void send(Player player, TurnOrderSnapshot snapshot);
    }

    private static Sender sender = (player, snapshot) -> {};
    private static Sender senderOverride;

    private TurnOrderSync() {}

    public static void setSender(Sender networkSender) {
        sender = networkSender;
    }

    public static void overrideSenderForTesting(Sender override) {
        senderOverride = override;
    }

    public static void clearSenderOverrideForTesting() {
        senderOverride = null;
    }

    public static void sync(ServerLevel level, Encounter encounter) {
        if (!enabled()) {
            return;
        }
        TurnOrderSnapshot snapshot = TurnOrderSnapshots.build(level, encounter);
        if (snapshot.isEmpty() || snapshot.equals(encounter.lastHudSnapshot())) {
            return;
        }
        encounter.setLastHudSnapshot(snapshot);
        sendToPlayers(level, encounter, snapshot);
    }

    public static void encounterEnding(ServerLevel level, Encounter encounter) {
        if (encounter.lastHudSnapshot() == null) {
            return;
        }
        sendToPlayers(level, encounter, TurnOrderSnapshot.empty(encounter.id()));
    }

    public static void participantRemoved(ServerLevel level, Encounter encounter, UUID participant) {
        if (encounter.lastHudSnapshot() == null) {
            return;
        }
        Participants.playerAnywhere(level, participant)
                .ifPresent(player -> activeSender().send(player, TurnOrderSnapshot.empty(encounter.id())));
    }

    private static boolean enabled() {
        return InitiativeConfig.hud().enabled() && InitiativeConfig.turns().enabled();
    }

    private static void sendToPlayers(ServerLevel level, Encounter encounter, TurnOrderSnapshot snapshot) {
        for (UUID participant : encounter.participants()) {
            if (level.getEntity(participant) instanceof Player player) {
                activeSender().send(player, snapshot);
            }
        }
    }

    private static Sender activeSender() {
        return senderOverride != null ? senderOverride : sender;
    }
}
