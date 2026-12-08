package studio.modroll.initiative.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import studio.modroll.initiative.Initiative;

public final class ActionSettings {

    private static volatile Map<ResourceLocation, JsonObject> settings = Map.of();

    private ActionSettings() {}

    public static Optional<JsonObject> get(ResourceLocation id) {
        return Optional.ofNullable(settings.get(id));
    }

    public static boolean enabled(ResourceLocation id, boolean fallback) {
        return get(id).map(json -> enabledOrFallback(id, json, fallback)).orElse(fallback);
    }

    private static boolean enabledOrFallback(ResourceLocation id, JsonObject json, boolean fallback) {
        JsonElement value = json.get("enabled");
        if (value == null) {
            return fallback;
        }
        if (!GsonHelper.isBooleanValue(value)) {
            Initiative.LOG.warn("Action settings for {} have a non-boolean \"enabled\"; leaving it {}", id, fallback);
            return fallback;
        }
        return value.getAsBoolean();
    }

    public static void replaceAll(Map<ResourceLocation, JsonObject> loaded) {
        settings = Map.copyOf(loaded);
    }

    public static void clearForTesting() {
        settings = Map.of();
    }
}
