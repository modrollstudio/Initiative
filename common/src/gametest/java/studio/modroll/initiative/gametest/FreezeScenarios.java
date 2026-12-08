package studio.modroll.initiative.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.AiFreeze;
import studio.modroll.initiative.turn.InitiativeEntry;
import studio.modroll.initiative.turn.TurnOrder;

public final class FreezeScenarios {

    private static final EncounterConfig TIGHT_BUBBLE = TestConfigs.encounters()
            .with("trigger_on_provoked_neutral", false)
            .with("trigger_radius", 1.0)
            .with("leave_radius", 8.0)
            .build();
    private static final TurnConfig FREEZE_ON = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 1000)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final TurnConfig FREEZE_ON_EFFECTS_IN_REAL_TIME = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 1000)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .with("effects_in_rounds", false)
            .build();
    /** A hurt witch drinks a healing potion on one tick in twenty: ten seconds is all but sure to see one. */
    private static final int DRINK_WINDOW_TICKS = 200;
    /** A potion takes 32 ticks to drink. */
    private static final int DRINK_TICKS = 40;

    private static final int FUSE_CHECK_TICKS = 20;
    private static final int FUSE_RESUME_TICKS = 5;

    private FreezeScenarios() {}

    public static void frozenMobHoldsStillAndActsOnItsTurn(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHuskWithAi(helper, 2, 2);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        requireCurrent(helper, player, player);
        Vec3[] baseline = new Vec3[1];
        float[] headYaw = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (!husk.onGround() || husk.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6) {
                        helper.fail("waiting for the knockback of the triggering hit to settle");
                    }
                })
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, husk, "a mob off its turn");
                    baseline[0] = husk.position();
                    headYaw[0] = husk.getYHeadRot();
                    orderAboutFace(husk);
                })
                .thenExecuteAfter(30, () -> {
                    double drift = husk.position().distanceTo(baseline[0]);
                    if (drift > 0.05) {
                        helper.fail("a frozen mob must not move under its own power but drifted " + drift + " blocks");
                    }
                    float turned = Math.abs(Mth.degreesDifference(headYaw[0], husk.getYHeadRot()));
                    if (turned > 2.0f) {
                        helper.fail("a frozen mob must ignore look orders but turned " + turned + " degrees");
                    }
                    turnOrder(helper, player).endTurn();
                })
                .thenExecuteAfter(2, () -> {
                    if (AiFreeze.isFrozen(husk.getUUID())) {
                        helper.fail("a mob must thaw on its own turn");
                    }
                    headYaw[0] = husk.getYHeadRot();
                    orderAboutFace(husk);
                })
                .thenExecuteAfter(2, () -> {
                    float turned = Math.abs(Mth.degreesDifference(headYaw[0], husk.getYHeadRot()));
                    if (turned < 8.0f) {
                        helper.fail(
                                "a thawed mob must act on its turn but its head only turned " + turned + " degrees");
                    }
                })
                .thenSucceed();
    }

    private static void orderAboutFace(Husk husk) {
        double yaw = Math.toRadians(husk.getYHeadRot());
        Vec3 behind = husk.position().add(Math.sin(yaw) * 10, husk.getEyeHeight(), -Math.cos(yaw) * 10);
        husk.getLookControl().setLookAt(behind.x, behind.y, behind.z);
        husk.getNavigation().moveTo(behind.x, husk.getY(), behind.z, 1.0);
    }

    public static void everyExitPathThawsFrozenState(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk dies = ScenarioSupport.spawnHuskWithAi(helper, 2, 2);
        Husk flees = ScenarioSupport.spawnHuskWithAi(helper, 4, 2);
        Husk vanishes = ScenarioSupport.spawnHuskWithAi(helper, 2, 4);
        Husk survivor = ScenarioSupport.spawnHuskWithAi(helper, 4, 4);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, dies, flees, vanishes, survivor));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1, 1, 1, 1), dies, flees, vanishes, survivor);
        Vec3 outside = helper.absoluteVec(new Vec3(1, 1, 12));
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, dies, "every husk after formation");
                    requireFrozen(helper, flees, "every husk after formation");
                    requireFrozen(helper, vanishes, "every husk after formation");
                    requireFrozen(helper, survivor, "every husk after formation");
                    dies.kill();
                })
                .thenExecuteAfter(2, () -> {
                    requireThawed(helper, dies, "death");
                    flees.teleportTo(outside.x, outside.y, outside.z);
                })
                .thenExecuteAfter(2, () -> {
                    requireThawed(helper, flees, "fleeing beyond the leave radius");
                    vanishes.discard();
                })
                .thenExecuteAfter(2, () -> {
                    requireThawed(helper, vanishes, "removal from the world (unload/dimension change)");
                    requireFrozen(helper, survivor, "a husk still in the running encounter");
                    player.discard();
                })
                .thenExecuteAfter(2, () -> {
                    if (EncounterManager.encounterContaining(helper.getLevel(), survivor.getUUID())
                            .isPresent()) {
                        helper.fail("the encounter must end once no player remains");
                    }
                    requireThawed(helper, survivor, "encounter end");
                    Set<UUID> leaked = AiFreeze.frozenUuids();
                    if (!leaked.isEmpty()) {
                        helper.fail("no frozen UUID may remain after all encounters end, but found " + leaked);
                    }
                })
                .thenSucceed();
    }

    public static void frozenMobStillTakesDamage(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHuskWithAi(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        float[] before = new float[1];
        helper.startSequence()
                .thenExecuteAfter(15, () -> {
                    requireFrozen(helper, husk, "the husk off its turn");
                    before[0] = husk.getHealth();
                    husk.hurt(helper.getLevel().damageSources().playerAttack(player), 2.0f);
                })
                .thenExecuteAfter(2, () -> {
                    if (husk.getHealth() >= before[0]) {
                        helper.fail("a frozen mob must still take damage normally");
                    }
                    requireFrozen(helper, husk, "the husk after being hit off-turn");
                    if (EncounterManager.encounterContaining(helper.getLevel(), husk.getUUID())
                            .isEmpty()) {
                        helper.fail("being hit must not remove the frozen mob from the encounter");
                    }
                })
                .thenSucceed();
    }

    public static void excludedTypeIsNeverFrozenButKeepsItsTurnSlot(GameTestHelper helper) {
        prepare(
                helper,
                TestConfigs.turns()
                        .with("turn_timeout_ticks", 1000)
                        .with("mob_turn_timeout_ticks", 1000)
                        .with("acting_marker_enabled", false)
                        .with("restrict_players_off_turn", false)
                        .with("no_freeze_types", Set.of("minecraft:husk"))
                        .build());
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHuskWithAi(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    if (AiFreeze.isFrozen(husk.getUUID())) {
                        helper.fail("an excluded entity type must never be frozen");
                    }
                    requireCurrent(helper, player, player);
                    boolean inOrder = turnOrder(helper, player).order().stream()
                            .map(InitiativeEntry::participant)
                            .anyMatch(husk.getUUID()::equals);
                    if (!inOrder) {
                        helper.fail("an excluded entity must still hold its slot in the turn order");
                    }
                })
                .thenSucceed();
    }

    public static void frozenMobStillTicksStatusEffects(GameTestHelper helper) {
        prepare(helper, FREEZE_ON_EFFECTS_IN_REAL_TIME);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHuskWithAi(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, husk, "the husk off its turn");
                    husk.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100));
                })
                .thenExecuteAfter(20, () -> {
                    MobEffectInstance effect = husk.getEffect(MobEffects.FIRE_RESISTANCE);
                    if (effect == null) {
                        helper.fail("the potion effect must still be present on the frozen mob");
                    }
                    if (effect.getDuration() >= 100) {
                        helper.fail("a potion effect must keep ticking down on a frozen mob (the entity tick "
                                + "is not skipped) but duration was " + effect.getDuration());
                    }
                    requireFrozen(helper, husk, "the husk through the whole observation");
                })
                .thenSucceed();
    }

    /** Hurt only once frozen, so it has no reason to drink before the freeze. */
    public static void aFrozenWitchDrinksNothing(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Witch witch = helper.spawn(EntityType.WITCH, new BlockPos(3, 1, 3));
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, witch));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), witch);
        witch.setHealth(witch.getMaxHealth());
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, witch, "the witch off its turn");
                    witch.setHealth(witch.getMaxHealth() - 4.0f);
                })
                .thenExecuteFor(DRINK_WINDOW_TICKS, () -> {
                    if (witch.isDrinkingPotion() || !witch.getMainHandItem().isEmpty()) {
                        helper.fail("a frozen witch must not drink");
                    }
                })
                .thenSucceed();
    }

    /** A mob that froze while using an item finishes it on its own turn, not before. */
    public static void aFrozenMobFinishesNoItemUntilItsTurn(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, husk, "the husk off its turn");
                    husk.setItemInHand(
                            InteractionHand.MAIN_HAND,
                            PotionContents.createItemStack(Items.POTION, Potions.FIRE_RESISTANCE));
                    husk.startUsingItem(InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(DRINK_TICKS, () -> {
                    if (husk.hasEffect(MobEffects.FIRE_RESISTANCE) || !husk.isUsingItem()) {
                        helper.fail("a frozen mob must not finish using an item");
                    }
                    turnOrder(helper, player).endTurn();
                })
                .thenExecuteAfter(DRINK_TICKS, () -> {
                    if (!husk.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                        helper.fail("a mob must finish using its item on its own turn");
                    }
                })
                .thenSucceed();
    }

    /** Lit once it has landed, since landing adds to a creeper's fuse, and checked before the fuse could run out. */
    public static void aFrozenCreepersFuseWaitsForItsTurn(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Creeper creeper = helper.spawn(EntityType.CREEPER, new BlockPos(3, 1, 3));
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, creeper));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), creeper);
        float[] lit = new float[1];
        helper.startSequence()
                .thenIdle(2)
                .thenWaitUntil(() -> helper.assertTrue(creeper.onGround(), "the creeper must land"))
                .thenExecute(() -> {
                    requireFrozen(helper, creeper, "the creeper off its turn");
                    creeper.setTarget(player);
                    creeper.setSwellDir(1);
                    lit[0] = creeper.getSwelling(1.0F);
                })
                .thenExecuteAfter(FUSE_CHECK_TICKS, () -> {
                    if (!creeper.isAlive() || creeper.getSwelling(1.0F) != lit[0] || creeper.getSwellDir() != 0) {
                        helper.fail("a frozen creeper's fuse must not burn");
                    }
                    turnOrder(helper, player).endTurn();
                })
                .thenExecuteAfter(FUSE_RESUME_TICKS, () -> {
                    if (creeper.getSwelling(1.0F) <= lit[0]) {
                        helper.fail("a creeper's fuse must burn again on its own turn");
                    }
                })
                .thenSucceed();
    }

    public static void freezeFlagOffThawsAndFreezesNothing(GameTestHelper helper) {
        prepare(helper, FREEZE_ON);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHuskWithAi(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireFrozen(helper, husk, "the husk while the freeze flag is on");
                    InitiativeConfig.overrideTurnsForTesting(TestConfigs.turns()
                            .with("turn_timeout_ticks", 1000)
                            .with("mob_turn_timeout_ticks", 1000)
                            .with("freeze_enabled", false)
                            .with("acting_marker_enabled", false)
                            .with("restrict_players_off_turn", false)
                            .build());
                })
                .thenExecuteAfter(2, () -> {
                    if (AiFreeze.isFrozen(husk.getUUID())) {
                        helper.fail("turning the freeze flag off must thaw every frozen mob");
                    }
                    if (!AiFreeze.frozenUuids().isEmpty()) {
                        helper.fail("no frozen state may linger once the freeze flag is off");
                    }
                    requireCurrent(helper, player, player);
                })
                .thenSucceed();
    }

    private static void prepare(GameTestHelper helper, TurnConfig turns) {
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(turns);
        InitiativeConfig.overrideActionsForTesting(ScenarioSupport.ACTIONS_OFF);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        ScenarioSupport.discardLeftoverHostilesNearby(helper);
    }

    private static TurnOrder turnOrder(GameTestHelper helper, Player player) {
        Encounter encounter = EncounterManager.encounterContaining(helper.getLevel(), player.getUUID())
                .orElse(null);
        if (encounter == null) {
            helper.fail("the encounter must form before its turn order can be inspected");
        }
        return encounter.turnOrder();
    }

    private static void requireCurrent(GameTestHelper helper, Player player, LivingEntity expected) {
        UUID current = turnOrder(helper, player).currentTurn().orElse(null);
        if (!expected.getUUID().equals(current)) {
            helper.fail("the current turn must belong to " + expected.getUUID() + " but was " + current);
        }
    }

    private static void requireFrozen(GameTestHelper helper, LivingEntity entity, String what) {
        if (!AiFreeze.isFrozen(entity.getUUID())) {
            helper.fail(what + " must be frozen");
        }
    }

    private static void requireThawed(GameTestHelper helper, LivingEntity entity, String exitPath) {
        if (AiFreeze.isFrozen(entity.getUUID())) {
            helper.fail(exitPath + " must thaw the mob");
        }
    }

    private static void cleanUp(LivingEntity... entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
