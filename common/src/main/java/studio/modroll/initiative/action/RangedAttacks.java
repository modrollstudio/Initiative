package studio.modroll.initiative.action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import studio.modroll.critfall.api.AttackContext;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.combat.AttackResult;
import studio.modroll.critfall.api.dice.RollMode;
import studio.modroll.critfall.combat.MissedShotHolder;
import studio.modroll.initiative.action.ActionEconomy.AttackStatus;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.roll.RollAnimation;
import studio.modroll.initiative.roll.RollAnimationSync;

public final class RangedAttacks {

    private static final int FULLY_DRAWN = 0;
    private static final float FULL_POWER = 1.0F;
    private static final float NO_SCATTER = 0.0F;
    private static final float TURN_AT_ONCE_DEGREES = 360.0F;
    private static final double CHEST_HEIGHT_FRACTION = 1.0 / 3.0;
    private static final double ARC_LIFT_PER_BLOCK = 0.2;

    private static List<AbstractArrow> loosedByMobShot;

    private RangedAttacks() {}

    static boolean active() {
        return ActionEconomy.active() && InitiativeConfig.actions().rangedAttacks();
    }

    public static boolean firesOnUse(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof CrossbowItem) {
            return CrossbowItem.isCharged(stack);
        }
        return item instanceof ProjectileWeaponItem || item instanceof TridentItem;
    }

    public static Optional<AttackStatus> useRefusal(ServerLevel level, Player player, ItemStack stack) {
        if (!active() || !firesOnUse(stack)) {
            return Optional.empty();
        }
        return EncounterManager.encounterContaining(level, player.getUUID())
                .flatMap(encounter -> refusal(encounter, player));
    }

    public static void refuseUse(Player player, AttackStatus status) {
        ActionEconomy.sendRejection(player, status);
        player.inventoryMenu.sendAllDataToRemote();
    }

    public static void lowerDrawnWeapon(Player player) {
        if (active() && player.isUsingItem() && firesOnUse(player.getUseItem())) {
            player.stopUsingItem();
        }
    }

    public static boolean allowsProjectile(ServerLevel level, Entity entity) {
        if (!active()
                || !(entity instanceof Projectile projectile)
                || !(projectile.getOwner() instanceof LivingEntity shooter)
                || !(projectile instanceof AbstractArrow || shooter instanceof Mob)) {
            return true;
        }
        Encounter encounter =
                EncounterManager.encounterContaining(level, shooter.getUUID()).orElse(null);
        if (encounter == null) {
            return true;
        }
        long now = level.getGameTime();
        Optional<RangedShot> multishotSibling = encounter.shotLoosedOnTick(shooter.getUUID(), now);
        if (multishotSibling.isEmpty()) {
            Optional<AttackStatus> refused = refusal(encounter, shooter);
            if (refused.isPresent()) {
                if (shooter instanceof Player player) {
                    ActionEconomy.sendRejection(player, refused.get());
                }
                return false;
            }
        }
        RangedShot shot = multishotSibling.orElseGet(() -> fire(level, encounter, shooter, now));
        encounter.recordShot(projectile.getUUID(), shot);
        if (loosedByMobShot != null && projectile instanceof AbstractArrow arrow) {
            loosedByMobShot.add(arrow);
        }
        return true;
    }

    static void land(
            ServerLevel level, Encounter encounter, LivingEntity shooter, LivingEntity target, DamageSource source) {
        if (!active() || !(source.getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        Optional<RangedShot> recorded =
                encounter.shotOf(arrow.getUUID()).filter(shot -> shot.shooter().equals(shooter.getUUID()));
        if (recorded.isEmpty()) {
            passThrough(arrow, target);
            return;
        }
        RangedShot shot = recorded.get();
        ActionConfig actions = InitiativeConfig.actions();
        double distance = shot.origin().distanceTo(target.position());
        if (distance > actions.rangedLongRangeBlocks()) {
            passThrough(arrow, target);
            if (shooter instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("initiative.action.out_of_range").withStyle(ChatFormatting.RED), true);
            }
            return;
        }
        boolean disadvantage = shot.inMelee()
                || distance > actions.rangedNormalRangeBlocks()
                || ActionEconomy.targetImposesDisadvantage(encounter, actions, target);
        RollMode mode = ActionEconomy.resolveMode(shot.advantage(), disadvantage);
        AttackContext context = attackContext(arrow, source).withMode(mode);
        CoverConfig cover = InitiativeConfig.cover();
        int acBonus = Cover.acBonus(Cover.against(level, shooter, shot.eye(), target, cover), cover);
        if (acBonus != 0) {
            context = context.withDefenderAcBonus(acBonus);
        }
        AttackResult result = RollService.performAttack(shooter, target, context);
        if (result.isHit()) {
            encounter.flags().breakHidden(target.getUUID());
            strike(level, arrow, target, source);
        } else {
            passThrough(arrow, target);
        }
        RollAnimationSync.play(
                shooter,
                target,
                RollAnimation.attack(result, shooter.getDisplayName().getString()));
    }

    static void landOpeningShot(
            ServerLevel level, Encounter encounter, LivingEntity shooter, LivingEntity target, DamageSource source) {
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        encounter.recordShot(arrow.getUUID(), loose(level, encounter, shooter, level.getGameTime()));
        land(level, encounter, shooter, target, source);
    }

    static boolean shootsOnItsTurn(Mob mob) {
        return active()
                && mob instanceof RangedAttackMob
                && (isRangedWeapon(mob.getMainHandItem()) || isRangedWeapon(mob.getOffhandItem()));
    }

    static boolean shoot(ServerLevel level, Encounter encounter, Mob mob, LivingEntity target) {
        if (mob.distanceTo(target) > InitiativeConfig.actions().rangedLongRangeBlocks()
                || !mob.hasLineOfSight(target)) {
            return false;
        }
        mob.lookAt(target, TURN_AT_ONCE_DEGREES, TURN_AT_ONCE_DEGREES);
        InteractionHand hand = mob.getMainHandItem().getItem() instanceof CrossbowItem
                ? InteractionHand.MAIN_HAND
                : InteractionHand.OFF_HAND;
        ItemStack crossbow = mob.getItemInHand(hand);
        loosedByMobShot = new ArrayList<>();
        try {
            if (mob instanceof CrossbowAttackMob crossbowMob && crossbow.getItem() instanceof CrossbowItem item) {
                if (!CrossbowItem.isCharged(crossbow)) {
                    crossbow.releaseUsing(level, mob, FULLY_DRAWN);
                }
                item.performShooting(level, mob, hand, crossbow, CrossbowItem.MOB_ARROW_POWER, NO_SCATTER, target);
                crossbowMob.onCrossbowAttackPerformed();
            } else {
                ((RangedAttackMob) mob).performRangedAttack(target, FULL_POWER);
                loosedByMobShot.forEach(projectile -> aimTrue(projectile, target));
            }
            return !loosedByMobShot.isEmpty();
        } finally {
            loosedByMobShot = null;
        }
    }

    private static void aimTrue(AbstractArrow projectile, LivingEntity target) {
        double dx = target.getX() - projectile.getX();
        double dy = target.getY(CHEST_HEIGHT_FRACTION) - projectile.getY();
        double dz = target.getZ() - projectile.getZ();
        double lift = Math.sqrt(dx * dx + dz * dz) * ARC_LIFT_PER_BLOCK;
        projectile.shoot(
                dx, dy + lift, dz, (float) projectile.getDeltaMovement().length(), NO_SCATTER);
    }

    static void forgetGoneArrows(ServerLevel level, Encounter encounter) {
        encounter.forgetShots(projectile -> level.getEntity(projectile) == null);
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem;
    }

    private static boolean costsAction(LivingEntity shooter, ActionConfig actions) {
        return !(shooter instanceof Player) || actions.singleAttackPerTurn();
    }

    private static Optional<AttackStatus> refusal(Encounter encounter, LivingEntity shooter) {
        if (!encounter.turnOrder().isActing(shooter.getUUID())) {
            return Optional.of(AttackStatus.NOT_YOUR_TURN);
        }
        if (encounter.held()) {
            return Optional.of(AttackStatus.WAITING);
        }
        if (costsAction(shooter, InitiativeConfig.actions())
                && !ActionEconomy.budgetOf(encounter, shooter).attackAvailable()) {
            return Optional.of(AttackStatus.NO_ACTION);
        }
        return Optional.empty();
    }

    private static RangedShot fire(ServerLevel level, Encounter encounter, LivingEntity shooter, long now) {
        if (costsAction(shooter, InitiativeConfig.actions())) {
            ActionEconomy.budgetOf(encounter, shooter).useAttack(AttackSources.perAction(shooter));
        }
        return loose(level, encounter, shooter, now);
    }

    private static RangedShot loose(ServerLevel level, Encounter encounter, LivingEntity shooter, long now) {
        ActionConfig actions = InitiativeConfig.actions();
        return new RangedShot(
                shooter.getUUID(),
                shooter.position(),
                shooter.getEyePosition(),
                ActionEconomy.consumeAttackerAdvantage(encounter, actions, shooter),
                hostileWithinReach(level, encounter, shooter, actions.attackReachBlocks()),
                now);
    }

    static boolean hostileWithinReach(ServerLevel level, Encounter encounter, LivingEntity shooter, double reach) {
        Encounter.Side side = encounter.side(shooter.getUUID());
        for (UUID participant : encounter.participants()) {
            if (encounter.side(participant) == side
                    || !(level.getEntity(participant) instanceof LivingEntity hostile)
                    || !hostile.isAlive()) {
                continue;
            }
            double dx = hostile.getX() - shooter.getX();
            double dz = hostile.getZ() - shooter.getZ();
            if (dx * dx + dz * dz <= reach * reach && hostile.hasLineOfSight(shooter)) {
                return true;
            }
        }
        return false;
    }

    private static AttackContext attackContext(AbstractArrow arrow, DamageSource source) {
        ItemStack weapon = arrow.getWeaponItem() == null ? ItemStack.EMPTY : arrow.getWeaponItem();
        return arrow instanceof ThrownTrident
                ? AttackContext.thrown(source, weapon)
                : AttackContext.projectile(source, weapon);
    }

    private static void passThrough(AbstractArrow arrow, LivingEntity target) {
        if (arrow instanceof MissedShotHolder missed) {
            missed.critfall$addMissed(target);
        }
    }

    private static void strike(ServerLevel level, AbstractArrow arrow, LivingEntity target, DamageSource source) {
        if (arrow instanceof StruckArrow struck) {
            struck.initiative$struck(target, source);
        }
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, arrow.getWeaponItem());
        if (arrow instanceof ThrownTrident) {
            return;
        }
        playVanillaHitSound(arrow);
        passThrough(arrow, target);
        boolean piercing = arrow.getPierceLevel() > 0;
        if (!piercing) {
            stickInto(target, arrow);
        }
    }

    private static void playVanillaHitSound(AbstractArrow arrow) {
        float vanillaPitch = 1.2F / (arrow.getRandom().nextFloat() * 0.2F + 0.9F);
        arrow.playSound(
                arrow.shotFromCrossbow() ? SoundEvents.CROSSBOW_HIT : SoundEvents.ARROW_HIT, 1.0F, vanillaPitch);
    }

    private static void stickInto(LivingEntity target, AbstractArrow arrow) {
        target.setArrowCount(target.getArrowCount() + 1);
        arrow.discard();
    }
}
