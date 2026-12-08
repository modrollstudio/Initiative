package studio.modroll.initiative.api;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.action.ActionGate;

public final class ActionRegistry {

    private static final Map<ResourceLocation, Action> ACTIONS = new LinkedHashMap<>();

    private ActionRegistry() {}

    public static void register(Action action) {
        synchronized (ACTIONS) {
            Action existing = ACTIONS.putIfAbsent(action.id(), action);
            if (existing != null) {
                throw new IllegalArgumentException("action " + action.id() + " is already registered");
            }
        }
    }

    public static Optional<Action> get(ResourceLocation id) {
        synchronized (ACTIONS) {
            return Optional.ofNullable(ACTIONS.get(id));
        }
    }

    public static Collection<Action> all() {
        synchronized (ACTIONS) {
            return List.copyOf(ACTIONS.values());
        }
    }

    public static ActionResult invoke(
            ServerLevel level, LivingEntity actor, ResourceLocation id, ActionRequest request) {
        return ActionGate.invoke(level, actor, id, request, null);
    }

    public static ActionResult invoke(
            ServerLevel level,
            LivingEntity actor,
            ResourceLocation id,
            ActionRequest request,
            ActionCost costOverride) {
        return ActionGate.invoke(level, actor, id, request, costOverride);
    }

    public static Optional<ActionStatus> check(
            ServerLevel level,
            LivingEntity actor,
            ResourceLocation id,
            ActionRequest request,
            ActionCost costOverride) {
        return ActionGate.check(level, actor, id, request, costOverride);
    }

    public static void clearForTesting() {
        synchronized (ACTIONS) {
            ACTIONS.clear();
        }
    }
}
