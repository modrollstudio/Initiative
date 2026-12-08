package studio.modroll.initiative.gametest;

import java.util.function.Consumer;
import studio.modroll.checks.api.BeforeCheckEvent;
import studio.modroll.checks.api.ChecksApi;

final class CheckEventScript {

    private static final Consumer<BeforeCheckEvent> NOTHING = event -> {};

    private static volatile Consumer<BeforeCheckEvent> script = NOTHING;
    private static boolean registered;

    private CheckEventScript() {}

    static void canceling(Runnable action) {
        during(BeforeCheckEvent::cancel, action);
    }

    static void withAdvantage(Runnable action) {
        during(BeforeCheckEvent::grantAdvantage, action);
    }

    private static void during(Consumer<BeforeCheckEvent> each, Runnable action) {
        register();
        script = each;
        try {
            action.run();
        } finally {
            script = NOTHING;
        }
    }

    private static synchronized void register() {
        if (!registered) {
            ChecksApi.onBeforeCheck(event -> script.accept(event));
            registered = true;
        }
    }
}
