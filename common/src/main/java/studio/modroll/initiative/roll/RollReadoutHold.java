package studio.modroll.initiative.roll;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import studio.modroll.initiative.config.RollAnimationConfig;

public final class RollReadoutHold {

    private static volatile Component pending;

    private RollReadoutHold() {}

    public static boolean hold(Component message, long nowMillis, RollAnimationConfig config) {
        if (!config.enabled() || !config.holdReadout() || !RollAnimationClientCache.tumbling(nowMillis, config)) {
            return false;
        }
        pending = message;
        return true;
    }

    public static Optional<Component> release(long nowMillis, RollAnimationConfig config) {
        Component held = pending;
        if (held == null || RollAnimationClientCache.tumbling(nowMillis, config)) {
            return Optional.empty();
        }
        pending = null;
        return Optional.of(held);
    }

    public static void clear() {
        pending = null;
    }
}
