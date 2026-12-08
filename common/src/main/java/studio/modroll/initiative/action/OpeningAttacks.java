package studio.modroll.initiative.action;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import studio.modroll.critfall.api.AttackDelivery;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

final class OpeningAttacks {

    private OpeningAttacks() {}

    static boolean intercept(ServerLevel level, LivingEntity attacker, LivingEntity target, DamageSource source) {
        AttackDelivery delivery = rollableDelivery(attacker, source);
        if (delivery == null) {
            return false;
        }
        Encounter encounter =
                EncounterManager.encounterContaining(level, target.getUUID()).orElse(null);
        if (encounter == null || !encounter.joinedBefore(target.getUUID(), level.getGameTime())) {
            return false;
        }
        if (EncounterManager.encounterContaining(level, attacker.getUUID()).isEmpty()) {
            EncounterManager.onCombat(attacker, target, delivery);
        }
        if (!encounter.contains(attacker.getUUID()) || !encounter.consumeOpeningAttack(attacker.getUUID())) {
            return false;
        }
        if (delivery == AttackDelivery.MELEE) {
            ActionEconomy.openingAttack(level, encounter, attacker, target);
        } else {
            RangedAttacks.landOpeningShot(level, encounter, attacker, target, source);
        }
        return true;
    }

    private static AttackDelivery rollableDelivery(LivingEntity attacker, DamageSource source) {
        if (source.getDirectEntity() == attacker
                && !source.is(DamageTypeTags.IS_PROJECTILE)
                && (source.is(DamageTypes.PLAYER_ATTACK)
                        || source.is(DamageTypes.MOB_ATTACK)
                        || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO))) {
            return AttackDelivery.MELEE;
        }
        if (source.getDirectEntity() instanceof AbstractArrow && RangedAttacks.active()) {
            return AttackDelivery.PROJECTILE;
        }
        return null;
    }
}
