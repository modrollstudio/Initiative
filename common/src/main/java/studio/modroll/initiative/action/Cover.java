package studio.modroll.initiative.action;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.config.CoverConfig;

public final class Cover {

    private static final double HITBOX_INSET = 0.1;

    public enum Tier {
        NONE,
        HALF,
        THREE_QUARTER,
        TOTAL
    }

    private Cover() {}

    public static Tier against(Level level, LivingEntity attacker, LivingEntity target, CoverConfig cover) {
        return against(level, attacker, attacker.getEyePosition(), target, cover);
    }

    public static Tier against(Level level, LivingEntity attacker, Vec3 eye, LivingEntity target, CoverConfig cover) {
        if (!cover.enabled()) {
            return Tier.NONE;
        }
        return tierOf(obstructedFraction(level, attacker, eye, target), cover);
    }

    private static double obstructedFraction(Level level, LivingEntity attacker, Vec3 eye, LivingEntity target) {
        AABB box = target.getBoundingBox().deflate(HITBOX_INSET);
        int obstructed = 0;
        int rays = 0;
        for (double x : new double[] {box.minX, box.maxX}) {
            for (double y : new double[] {box.minY, box.maxY}) {
                for (double z : new double[] {box.minZ, box.maxZ}) {
                    rays++;
                    if (isObstructed(level, attacker, eye, new Vec3(x, y, z))) {
                        obstructed++;
                    }
                }
            }
        }
        return (double) obstructed / rays;
    }

    private static boolean isObstructed(Level level, LivingEntity attacker, Vec3 eye, Vec3 corner) {
        ClipContext context =
                new ClipContext(eye, corner, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker);
        return level.clip(context).getType() == HitResult.Type.BLOCK;
    }

    static Tier tierOf(double obstructedFraction, CoverConfig cover) {
        if (obstructedFraction >= 1.0) {
            return Tier.TOTAL;
        }
        if (obstructedFraction >= cover.threeQuarterCoverThreshold()) {
            return Tier.THREE_QUARTER;
        }
        if (obstructedFraction >= cover.halfCoverThreshold()) {
            return Tier.HALF;
        }
        return Tier.NONE;
    }

    static boolean blocksAttack(Tier tier, CoverConfig cover) {
        return tier == Tier.TOTAL && cover.totalCoverBlocksAttack();
    }

    static int acBonus(Tier tier, CoverConfig cover) {
        return switch (tier) {
            case NONE -> 0;
            case HALF -> cover.halfCoverAcBonus();
            case THREE_QUARTER, TOTAL -> cover.threeQuarterCoverAcBonus();
        };
    }
}
