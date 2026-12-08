package studio.modroll.initiative.ui;

import java.util.Optional;

public final class ActionUiClientCache {

    private static volatile ActionUiSnapshot current;

    private ActionUiClientCache() {}

    public static void accept(ActionUiSnapshot snapshot) {
        current = snapshot.yourTurn() ? snapshot : null;
    }

    public static Optional<ActionUiSnapshot> current() {
        return Optional.ofNullable(current);
    }

    public static void clear() {
        current = null;
    }
}
