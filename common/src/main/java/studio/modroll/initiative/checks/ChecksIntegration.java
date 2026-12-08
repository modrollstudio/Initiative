package studio.modroll.initiative.checks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.api.Attacks;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.EncounterManager;

public final class ChecksIntegration {

    public static final String MOD_ID = "checks";
    private static final int ONE_ATTACK = 1;

    private static volatile boolean present;

    private ChecksIntegration() {}

    public static void setPresent(boolean installed) {
        present = installed;
    }

    public static boolean present() {
        return present;
    }

    public static boolean enabled() {
        return present && InitiativeConfig.checks().enabled();
    }

    public static boolean active() {
        return enabled() && ChecksBridge.skillsLoaded();
    }

    public static void register() {
        if (present) {
            ChecksBridge.addRestBlocker();
            Attacks.register(ChecksIntegration::attacksPerAction);
        }
    }

    static int attacksPerAction(LivingEntity creature) {
        boolean extraAttackOn = enabled() && InitiativeConfig.checks().extraAttack();
        return extraAttackOn ? ChecksBridge.attacksPerAction(creature) : ONE_ATTACK;
    }

    static boolean blocksShortRest(ServerPlayer player) {
        return enabled()
                && InitiativeConfig.checks().blockShortRests()
                && EncounterManager.encounterContaining(player.serverLevel(), player.getUUID())
                        .isPresent();
    }
}
