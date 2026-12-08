package studio.modroll.initiative.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.Collection;
import java.util.function.Function;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.ChecksConfig;
import studio.modroll.initiative.config.ConfigSource;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.GrappleConfig;
import studio.modroll.initiative.config.RollAnimationConfig;
import studio.modroll.initiative.config.TurnConfig;

public final class TestConfigs {

    private TestConfigs() {}

    public static Overrides<EncounterConfig> encounters() {
        return new Overrides<>("encounters", EncounterConfig::fromJson);
    }

    public static Overrides<TurnConfig> turns() {
        return new Overrides<>("turns", TurnConfig::fromJson);
    }

    public static Overrides<ActionConfig> actions() {
        return new Overrides<>("actions", ActionConfig::fromJson);
    }

    public static Overrides<CoverConfig> cover() {
        return new Overrides<>("cover", CoverConfig::fromJson);
    }

    public static Overrides<GrappleConfig> grapple() {
        return new Overrides<>("grapple", GrappleConfig::fromJson);
    }

    public static Overrides<RollAnimationConfig> rollAnimation() {
        return new Overrides<>("roll_animation", RollAnimationConfig::fromJson);
    }

    public static Overrides<ChecksConfig> checks() {
        return new Overrides<>("checks", ChecksConfig::fromJson);
    }

    public static final class Overrides<T> {

        private final String section;
        private final Function<ConfigSource, T> reader;
        private final JsonObject root =
                JsonParser.parseString(ConfigSource.defaultsJson()).getAsJsonObject();

        private Overrides(String section, Function<ConfigSource, T> reader) {
            this.section = section;
            this.reader = reader;
        }

        public Overrides<T> with(String key, Object value) {
            root.getAsJsonObject(section).add(key, json(value));
            return this;
        }

        public T build() {
            ConfigSource source = ConfigSource.of(root);
            T config = reader.apply(source);
            if (!source.issues().isEmpty()) {
                throw new IllegalArgumentException(section + " overrides are not a valid config: " + source.issues());
            }
            return config;
        }
    }

    private static JsonElement json(Object value) {
        return switch (value) {
            case Boolean flag -> new JsonPrimitive(flag);
            case Number number -> new JsonPrimitive(number);
            case Collection<?> items -> {
                JsonArray array = new JsonArray();
                items.forEach(item -> array.add(item.toString()));
                yield array;
            }
            default -> throw new IllegalArgumentException("no JSON form for " + value);
        };
    }
}
