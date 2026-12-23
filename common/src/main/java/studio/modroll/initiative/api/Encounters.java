package studio.modroll.initiative.api;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import studio.modroll.critfall.api.AttackDelivery;
import studio.modroll.initiative.encounter.Allies;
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

    /**
     * Names the player a mob fights for, for creatures vanilla can't tame. In that player's fight it acts right after
     * them. Tamed animals need no call.
     */
    public static void allies(Function<Mob, Optional<UUID>> owner) {
        Allies.onOwner(owner);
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
