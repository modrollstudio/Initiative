package studio.modroll.initiative.api;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.critfall.api.AttackDelivery;
import studio.modroll.initiative.encounter.EncounterManager;

/** Who is in a fight, and fights another mod starts. Since 0.3.3. */
public final class Encounters {

    private Encounters() {}

    public static boolean inFight(LivingEntity entity) {
        return entity.level() instanceof ServerLevel level
                && EncounterManager.encounterContaining(level, entity.getUUID()).isPresent();
    }

    /**
     * {@code attacker} is about to hurt {@code target} in a way Initiative doesn't see, such as through Critfall's
     * {@code RollService}: a fight starts or takes them in by the rules a vanilla hit follows. Ask before the hurt,
     * while both are alive.
     */
    public static void engage(LivingEntity attacker, LivingEntity target) {
        EncounterManager.onCombat(attacker, target, AttackDelivery.SPELL);
    }

    /**
     * Spends {@code entity}'s reaction in its fight until its next turn starts, as a spell that takes it away does: no
     * opportunity attack, and no reaction of another mod's. False when it is in no fight or has already spent it.
     * Since 0.3.4.
     */
    public static boolean spendReaction(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        return EncounterManager.encounterContaining(level, entity.getUUID())
                .filter(encounter -> encounter.flags().hasReaction(entity.getUUID()))
                .map(encounter -> {
                    encounter.flags().useReaction(entity.getUUID());
                    return true;
                })
                .orElse(false);
    }
}
