package studio.modroll.initiative.action;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import studio.modroll.initiative.Initiative;

/**
 * Conditions any mod's mob effects bring into a fight, through two tags: one in {@code #initiative:incapacitating}
 * takes its holder's actions and reactions and passes its turns, one in {@code #initiative:immobilizing} leaves it no
 * movement. Both also end a Dodge.
 */
public final class Conditions {

    public static final TagKey<MobEffect> INCAPACITATING = tag("incapacitating");
    public static final TagKey<MobEffect> IMMOBILIZING = tag("immobilizing");

    private Conditions() {}

    public static boolean incapacitated(LivingEntity entity) {
        return has(entity, INCAPACITATING);
    }

    public static boolean immobilized(LivingEntity entity) {
        return has(entity, IMMOBILIZING);
    }

    private static boolean has(LivingEntity entity, TagKey<MobEffect> tag) {
        return entity.getActiveEffectsMap().keySet().stream().anyMatch(effect -> effect.is(tag));
    }

    private static TagKey<MobEffect> tag(String path) {
        return TagKey.create(Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, path));
    }
}
