package studio.modroll.initiative.hud;

import java.util.Optional;

public final class TurnOrderClientCache {

    private static volatile TurnOrderSnapshot current;

    private TurnOrderClientCache() {}

    public static void accept(TurnOrderSnapshot snapshot) {
        if (!snapshot.isEmpty()) {
            current = snapshot;
            return;
        }
        TurnOrderSnapshot cached = current;
        if (cached != null && cached.encounterId().equals(snapshot.encounterId())) {
            current = null;
        }
    }

    public static Optional<TurnOrderSnapshot> current() {
        return Optional.ofNullable(current);
    }

    public static void clear() {
        current = null;
    }
}
