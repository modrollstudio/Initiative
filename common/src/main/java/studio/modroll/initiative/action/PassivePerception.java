package studio.modroll.initiative.action;

import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.checks.ChecksBridge;
import studio.modroll.initiative.checks.ChecksIntegration;
import studio.modroll.initiative.encounter.Encounter;

final class PassivePerception {

    private PassivePerception() {}

    static void revealHidersSpottedBy(Encounter encounter, LivingEntity watcher) {
        Map<UUID, Integer> stealthByHider = encounter.flags().hiddenStealth();
        if (stealthByHider.isEmpty() || !ChecksIntegration.active()) {
            return;
        }
        Encounter.Side watcherSide = encounter.side(watcher.getUUID());
        int perception = ChecksBridge.passivePerception(watcher);
        stealthByHider.forEach((hider, stealth) -> {
            if (encounter.side(hider) != watcherSide && perception >= stealth) {
                encounter.flags().breakHidden(hider);
            }
        });
    }
}
