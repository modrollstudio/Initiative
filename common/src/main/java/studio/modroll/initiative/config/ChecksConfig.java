package studio.modroll.initiative.config;

import static studio.modroll.initiative.config.ConfigValue.BOOLEAN;

public record ChecksConfig(boolean enabled, boolean blockShortRests, boolean extraAttack) {

    public static ChecksConfig fromJson(ConfigSource source) {
        ConfigSection checks = source.section("checks");
        return new ChecksConfig(
                checks.read("enabled", BOOLEAN),
                checks.read("block_short_rests", BOOLEAN),
                checks.read("extra_attack", BOOLEAN));
    }
}
