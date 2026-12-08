package studio.modroll.initiative.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.RollService;
import studio.modroll.initiative.action.ActionEconomy;
import studio.modroll.initiative.action.ActionEconomy.ActionOutcome;
import studio.modroll.initiative.action.NativeActions;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class NativeActionScenarios {

    private static final EncounterConfig TIGHT_BUBBLE = TestConfigs.encounters()
            .with("trigger_on_provoked_neutral", false)
            .with("trigger_radius", 1.0)
            .with("leave_radius", 30.0)
            .build();
    private static final TurnConfig TURNS = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 1000)
            .with("freeze_enabled", false)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final ActionConfig ACTIONS = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .build();
    private static final ActionConfig SHOVE_OFF = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .with("shove", false)
            .build();
    private static final ActionConfig BLINK_OFF = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .with("ender_pearl_blink", false)
            .build();
    private static final ActionConfig REEL_OFF = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .with("fishing_rod_reel", false)
            .build();

    private static final List<Integer> PLAYER_FIRST = List.of(20, 1);
    private static final List<Integer> HUSK_FIRST = List.of(1, 20);
    private static final double MOVED = 1.0e-3;
    private static final double STILL = 1.0e-6;

    private NativeActionScenarios() {}

    public static void shoveWinKnocksTargetBack(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        ScenarioSupport.clearKnockback(husk);
        ScenarioSupport.forceD20Faces(ScenarioSupport.ACTOR_WINS_CONTEST);
        try {
            NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
            if (attempt.status() != ActionOutcome.PERFORMED || !attempt.knockedBack()) {
                helper.fail("a won shove must knock back but was " + attempt.status() + "/" + attempt.knockedBack());
            }
        } finally {
            RollService.resetRoller();
        }
        Vec3 delta = husk.getDeltaMovement();
        if (delta.horizontalDistanceSqr() <= MOVED) {
            helper.fail("a won shove must give the target horizontal knockback but delta was " + delta);
        }
        double away = delta.x * (husk.getX() - player.getX()) + delta.z * (husk.getZ() - player.getZ());
        if (away <= 0) {
            helper.fail("the knockback must push the target away from the shover but pointed toward it");
        }
        if (encounter.budget().actionAvailable()) {
            helper.fail("a shove must consume the action");
        }
        helper.succeed();
    }

    public static void shoveLossDoesNothingButSpendsAction(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        ScenarioSupport.clearKnockback(husk);
        ScenarioSupport.forceD20Faces(ScenarioSupport.ACTOR_LOSES_CONTEST);
        try {
            NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
            if (attempt.status() != ActionOutcome.PERFORMED || attempt.knockedBack()) {
                helper.fail(
                        "a lost shove must not knock back but was " + attempt.status() + "/" + attempt.knockedBack());
            }
        } finally {
            RollService.resetRoller();
        }
        if (husk.getDeltaMovement().horizontalDistanceSqr() >= STILL) {
            helper.fail("a lost shove must not move the target");
        }
        if (encounter.budget().actionAvailable()) {
            helper.fail("a lost shove must still spend the action");
        }
        helper.succeed();
    }

    public static void shoveOutOfReachIsRejected(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 10, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.OUT_OF_REACH || attempt.knockedBack()) {
            helper.fail("an out-of-reach shove must be OUT_OF_REACH but was " + attempt.status());
        }
        if (!encounter.budget().actionAvailable()) {
            helper.fail("a rejected shove must not spend the action");
        }
        helper.succeed();
    }

    public static void shoveOutOfTurnIsRejected(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, HUSK_FIRST, husk);
        encounterOf(helper, player);
        ScenarioSupport.clearKnockback(husk);
        NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.NOT_YOUR_TURN) {
            helper.fail("an out-of-turn shove must be NOT_YOUR_TURN but was " + attempt.status());
        }
        if (husk.getDeltaMovement().horizontalDistanceSqr() >= STILL) {
            helper.fail("a rejected shove must not move the target");
        }
        helper.succeed();
    }

    public static void shoveOffIsRejected(GameTestHelper helper) {
        prepare(helper, SHOVE_OFF);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.DISABLED) {
            helper.fail("shove off must reject with DISABLED but was " + attempt.status());
        }
        if (ActionEconomy.dodge(helper.getLevel(), player) != ActionOutcome.PERFORMED) {
            helper.fail("a disabled shove must leave the turn's action intact");
        }
        helper.succeed();
    }

    public static void nativeActionWithoutAnActionIsRejected(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        if (ActionEconomy.dash(helper.getLevel(), player) != ActionOutcome.PERFORMED) {
            helper.fail("the dash that spends the action must succeed");
        }
        NativeActions.ShoveAttempt attempt = NativeActions.shove(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.NO_ACTION) {
            helper.fail("a shove with no action left must be NO_ACTION but was " + attempt.status());
        }
        helper.succeed();
    }

    public static void blinkConsumesPearlAndAction(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        player.getInventory().add(new ItemStack(Items.ENDER_PEARL));
        double startX = player.getX();
        double startY = player.getY();
        double startZ = player.getZ();
        ActionOutcome status = NativeActions.blink(helper.getLevel(), player);
        if (status != ActionOutcome.PERFORMED) {
            helper.fail("blink with a pearl must be PERFORMED but was " + status);
        }
        if (countPearls(player) != 0) {
            helper.fail("blink must consume exactly one ender pearl");
        }
        if (Math.abs(player.getZ() - (startZ + 8.0)) > 0.5 || Math.abs(player.getX() - startX) > 0.5) {
            helper.fail("blink must teleport ~8 blocks along facing (+Z) but landed at " + player.position());
        }
        if (Math.abs(player.getY() - startY) > 1.0e-6) {
            helper.fail("blink must preserve Y (horizontal teleport)");
        }
        if (encounter.budget().actionAvailable()) {
            helper.fail("blink must consume the action");
        }
        helper.succeed();
    }

    public static void blinkWithoutPearlIsRejected(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        double startZ = player.getZ();
        ActionOutcome status = NativeActions.blink(helper.getLevel(), player);
        if (status != ActionOutcome.MISSING_ITEM) {
            helper.fail("blink without a pearl must be MISSING_ITEM but was " + status);
        }
        if (Math.abs(player.getZ() - startZ) > 1.0e-6) {
            helper.fail("a rejected blink must not teleport");
        }
        if (ActionEconomy.dodge(helper.getLevel(), player) != ActionOutcome.PERFORMED) {
            helper.fail("a rejected blink must leave the turn's action intact");
        }
        helper.succeed();
    }

    public static void blinkOffIsRejected(GameTestHelper helper) {
        prepare(helper, BLINK_OFF);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        player.getInventory().add(new ItemStack(Items.ENDER_PEARL));
        ActionOutcome status = NativeActions.blink(helper.getLevel(), player);
        if (status != ActionOutcome.DISABLED) {
            helper.fail("blink off must be DISABLED but was " + status);
        }
        if (countPearls(player) != 1) {
            helper.fail("a disabled blink must not consume the pearl");
        }
        helper.succeed();
    }

    public static void reelWinPullsTargetTowardActor(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        ScenarioSupport.clearKnockback(husk);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        ScenarioSupport.forceD20Faces(ScenarioSupport.ACTOR_WINS_CONTEST);
        try {
            NativeActions.ReelAttempt attempt = NativeActions.reel(helper.getLevel(), player, husk);
            if (attempt.status() != ActionOutcome.PERFORMED || !attempt.pulled()) {
                helper.fail("a won reel must pull but was " + attempt.status() + "/" + attempt.pulled());
            }
        } finally {
            RollService.resetRoller();
        }
        Vec3 delta = husk.getDeltaMovement();
        if (delta.horizontalDistanceSqr() <= MOVED) {
            helper.fail("a won reel must give the target horizontal velocity but delta was " + delta);
        }
        double toward = delta.x * (player.getX() - husk.getX()) + delta.z * (player.getZ() - husk.getZ());
        if (toward <= 0) {
            helper.fail("the pull must move the target toward the actor but pointed away");
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue() != 1) {
            helper.fail("reel must use one durability on the rod");
        }
        if (encounter.budget().actionAvailable()) {
            helper.fail("reel must consume the action");
        }
        helper.succeed();
    }

    public static void reelLossDoesNotMoveButUsesRodAndAction(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        ScenarioSupport.clearKnockback(husk);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        ScenarioSupport.forceD20Faces(ScenarioSupport.ACTOR_LOSES_CONTEST);
        try {
            NativeActions.ReelAttempt attempt = NativeActions.reel(helper.getLevel(), player, husk);
            if (attempt.status() != ActionOutcome.PERFORMED || attempt.pulled()) {
                helper.fail("a lost reel must not pull but was " + attempt.status() + "/" + attempt.pulled());
            }
        } finally {
            RollService.resetRoller();
        }
        if (husk.getDeltaMovement().horizontalDistanceSqr() >= STILL) {
            helper.fail("a lost reel must not move the target");
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue() != 1) {
            helper.fail("a lost reel still uses the rod");
        }
        if (encounter.budget().actionAvailable()) {
            helper.fail("a lost reel still spends the action");
        }
        helper.succeed();
    }

    public static void reelWithoutRodIsRejected(GameTestHelper helper) {
        prepare(helper, ACTIONS);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        NativeActions.ReelAttempt attempt = NativeActions.reel(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.MISSING_ITEM || attempt.pulled()) {
            helper.fail("a reel without a rod must be MISSING_ITEM but was " + attempt.status());
        }
        if (ActionEconomy.dodge(helper.getLevel(), player) != ActionOutcome.PERFORMED) {
            helper.fail("a rejected reel must leave the turn's action intact");
        }
        helper.succeed();
    }

    public static void reelOffIsRejected(GameTestHelper helper) {
        prepare(helper, REEL_OFF);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 1);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        encounterOf(helper, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        NativeActions.ReelAttempt attempt = NativeActions.reel(helper.getLevel(), player, husk);
        if (attempt.status() != ActionOutcome.DISABLED) {
            helper.fail("reel off must be DISABLED but was " + attempt.status());
        }
        if (player.getItemInHand(InteractionHand.MAIN_HAND).getDamageValue() != 0) {
            helper.fail("a disabled reel must not use the rod");
        }
        helper.succeed();
    }

    private static int countPearls(Player player) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
                count += player.getInventory().getItem(slot).getCount();
            }
        }
        return count;
    }

    private static void prepare(GameTestHelper helper, ActionConfig actions) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(TURNS);
        InitiativeConfig.overrideActionsForTesting(actions);
        InitiativeConfig.overrideChecksForTesting(ScenarioSupport.CHECKS_OFF);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        ScenarioSupport.discardLeftoverHostilesNearby(helper);
    }

    private static Encounter encounterOf(GameTestHelper helper, Player player) {
        Encounter encounter = EncounterManager.encounterContaining(helper.getLevel(), player.getUUID())
                .orElse(null);
        if (encounter == null) {
            helper.fail("the encounter must form before the scenario can continue");
        }
        return encounter;
    }

    private static void cleanUp(LivingEntity... entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
