package studio.modroll.initiative.api;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.critfall.api.AttackDelivery;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class Encounters {

    private Encounters() {}

    public static boolean inFight(LivingEntity entity) {
        return entity.level() instanceof ServerLevel level
                && EncounterManager.encounterContaining(level, entity.getUUID()).isPresent();
    }

    public static void engage(LivingEntity attacker, LivingEntity target) {
        EncounterManager.onCombat(attacker, target, AttackDelivery.SPELL);
    }

    public static boolean spendReaction(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        Optional<Encounter> withReactionLeft = EncounterManager.encounterContaining(level, entity.getUUID())
                .filter(encounter -> encounter.flags().reactionAvailable(entity.getUUID()));
        withReactionLeft.ifPresent(encounter -> encounter.flags().useReaction(entity.getUUID()));
        return withReactionLeft.isPresent();
    }
}
