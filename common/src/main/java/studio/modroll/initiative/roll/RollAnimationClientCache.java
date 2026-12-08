package studio.modroll.initiative.roll;

import java.util.Optional;
import studio.modroll.initiative.config.RollAnimationConfig;

public final class RollAnimationClientCache {

    private static final long MILLIS_PER_TICK = 50L;

    private record Playing(RollAnimation animation, long startedAtMillis) {}

    private static volatile Playing current;

    private RollAnimationClientCache() {}

    public static void accept(RollAnimation animation, long nowMillis) {
        current = new Playing(animation, nowMillis);
    }

    public static Optional<RollFrame> frame(long nowMillis, RollAnimationConfig config) {
        Playing playing = current;
        if (playing == null) {
            return Optional.empty();
        }
        RollFrame frame = RollFrame.at(playing.animation(), elapsedTicks(playing, nowMillis), config);
        if (frame.finished()) {
            current = null;
            return Optional.empty();
        }
        return Optional.of(frame);
    }

    public static boolean tumbling(long nowMillis, RollAnimationConfig config) {
        Playing playing = current;
        return playing != null && elapsedTicks(playing, nowMillis) < config.tumbleTicks();
    }

    public static void clear() {
        current = null;
    }

    private static int elapsedTicks(Playing playing, long nowMillis) {
        return (int) ((nowMillis - playing.startedAtMillis()) / MILLIS_PER_TICK);
    }
}
