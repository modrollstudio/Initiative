package studio.modroll.initiative.action;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.entity.Mob;
import studio.modroll.initiative.api.MobTurn;
import studio.modroll.initiative.config.InitiativeConfig;

public final class CustomMobTurns {

    private record Handler(Predicate<Mob> handles, MobTurn turn) {}

    private static final List<Handler> HANDLERS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Mob>> HIDERS = new CopyOnWriteArrayList<>();

    private CustomMobTurns() {}

    public static void register(Predicate<Mob> handles, MobTurn turn) {
        HANDLERS.add(new Handler(handles, turn));
    }

    public static void addJoinsHidden(Predicate<Mob> hides) {
        HIDERS.add(hides);
    }

    public static boolean enabled() {
        return ActionEconomy.active() && InitiativeConfig.turns().customMobTurns();
    }

    static Optional<MobTurn> handlerFor(Mob mob) {
        if (!enabled()) {
            return Optional.empty();
        }
        return HANDLERS.stream()
                .filter(handler -> handler.handles().test(mob))
                .map(Handler::turn)
                .findFirst();
    }

    public static boolean joinsHidden(Mob mob) {
        return HIDERS.stream().anyMatch(hides -> hides.test(mob));
    }
}
