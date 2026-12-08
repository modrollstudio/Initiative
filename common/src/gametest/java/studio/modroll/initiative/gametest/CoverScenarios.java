package studio.modroll.initiative.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.combat.AttackOutcome;
import studio.modroll.critfall.api.combat.AttackResult;
import studio.modroll.initiative.action.ActionEconomy;
import studio.modroll.initiative.action.ActionEconomy.AttackAttempt;
import studio.modroll.initiative.action.ActionEconomy.AttackStatus;
import studio.modroll.initiative.action.BlockPlacement;
import studio.modroll.initiative.action.Reactions;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class CoverScenarios {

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
            .with("attack_reach_blocks", 32.0)
            .with("end_turn_when_spent", true)
            .with("hide_observer_perception_bonus", 10)
            .build();
    private static final ActionConfig ACTIONS_MULTI = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("single_attack_per_turn", false)
            .with("attack_reach_blocks", 32.0)
            .with("end_turn_when_spent", true)
            .with("hide_observer_perception_bonus", 10)
            .build();

    private static final CoverConfig COVER_DEFAULT = TestConfigs.cover().build();
    private static final CoverConfig COVER_TQ_AT_HALF = TestConfigs.cover()
            .with("half_cover_threshold", 0.25)
            .with("three_quarter_cover_threshold", 0.5)
            .build();

    private static final CoverConfig COVER_DISABLED =
            TestConfigs.cover().with("enabled", false).build();
    private static final CoverConfig COVER_BUILD_FREE =
            TestConfigs.cover().with("block_placement_costs_movement", false).build();

    private static final List<Integer> PLAYER_FIRST = List.of(20, 1);

    private CoverScenarios() {}

    public static void openLineOfSightAppliesNoCover(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        AttackResult result = driveAttack(helper, player, husk, 15);
        if (result.defenderAcBonus() != 0) {
            helper.fail("an open line of sight must grant no cover but gave +" + result.defenderAcBonus());
        }
        if (result.armorClass() != result.baseArmorClass()) {
            helper.fail("no cover must leave the effective AC equal to the base AC");
        }
        helper.succeed();
    }

    public static void halfCoverTurnsAHitIntoAMiss(GameTestHelper helper) {
        prepare(helper, ACTIONS_MULTI, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        AttackResult open = driveAttack(helper, player, husk, 10);
        int baseAc = open.baseArmorClass();
        int attackBonus = open.attackTotal() - open.natural();
        int naturalLandingOnBaseAc = baseAc - attackBonus;
        if (naturalLandingOnBaseAc < 2 || naturalLandingOnBaseAc > 19) {
            helper.fail(
                    "scenario needs a mid-range natural to sit on the base AC but computed " + naturalLandingOnBaseAc);
        }
        placeWall(helper, HALF_COVER_HEIGHT);
        AttackResult covered = driveAttack(helper, player, husk, naturalLandingOnBaseAc);
        if (covered.defenderAcBonus() != 2) {
            helper.fail("half cover must feed +2 to Critfall but fed +" + covered.defenderAcBonus());
        }
        if (covered.baseArmorClass() != baseAc) {
            helper.fail("cover must not change the base AC: was " + baseAc + " now " + covered.baseArmorClass());
        }
        if (covered.armorClass() != baseAc + 2) {
            helper.fail("half cover must raise the effective AC by 2 but was " + covered.armorClass());
        }
        if (covered.attackTotal() < baseAc) {
            helper.fail("the covered roll must still clear the base AC to prove the flip is cover's doing");
        }
        if (covered.outcome() != AttackOutcome.MISS) {
            helper.fail("the roll that clears base AC must miss once cover raises it but was " + covered.outcome());
        }
        helper.succeed();
    }

    public static void loweredThresholdsPromoteHalfToThreeQuarter(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_TQ_AT_HALF);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        placeWall(helper, HALF_COVER_HEIGHT);
        AttackResult result = driveAttack(helper, player, husk, 15);
        if (result.defenderAcBonus() != 5) {
            helper.fail("with the three-quarter threshold at the half-blocked fraction the bonus must be +5 but was +"
                    + result.defenderAcBonus());
        }
        if (result.armorClass() != result.baseArmorClass() + 5) {
            helper.fail("three-quarter cover must raise the effective AC by 5");
        }
        helper.succeed();
    }

    public static void totalCoverRejectsTheAttackAndKeepsTheAction(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        placeWall(helper, TOTAL_COVER_HEIGHT);
        float before = husk.getHealth();
        ScenarioSupport.ScriptedDice dice = ScenarioSupport.forceCountedDice(true);
        try {
            AttackAttempt attempt = ActionEconomy.attack(helper.getLevel(), player, husk);
            if (attempt.status() != AttackStatus.TOTAL_COVER) {
                helper.fail("total cover must reject the attack but was " + attempt.status());
            }
            if (dice.d20Draws != 0) {
                helper.fail("a rejected attack must not roll but drew " + dice.d20Draws);
            }
        } finally {
            RollService.resetRoller();
        }
        if (husk.getHealth() != before) {
            helper.fail("a rejected attack must not damage the target");
        }
        if (ActionEconomy.dodge(helper.getLevel(), player) != ActionEconomy.ActionOutcome.PERFORMED) {
            helper.fail("total cover must leave the turn's action intact");
        }
        helper.succeed();
    }

    public static void coverRecomputesPerAttack(GameTestHelper helper) {
        prepare(helper, ACTIONS_MULTI, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        placeWall(helper, HALF_COVER_HEIGHT);
        AttackResult behindWall = driveAttack(helper, player, husk, 2);
        if (behindWall.defenderAcBonus() != 2) {
            helper.fail("shooting through the wall must give half cover but gave +" + behindWall.defenderAcBonus());
        }
        clearWallZone(helper);
        AttackResult clearShot = driveAttack(helper, player, husk, 2);
        if (clearShot.defenderAcBonus() != 0) {
            helper.fail("cover must recompute from live geometry, not cache: without the wall it must be +0 but was +"
                    + clearShot.defenderAcBonus());
        }
        helper.succeed();
    }

    public static void opportunityAttackRespectsTotalCover(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 4);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        placeWall(helper, TOTAL_COVER_HEIGHT);
        float before = player.getHealth();
        Vec3 from = player.position();
        Reactions.onMovedWithinTurn(helper.getLevel(), encounter, player, from, from.add(-6, 0, 0));
        if (!encounter.flags().reactionAvailable(husk.getUUID())) {
            helper.fail("total cover must suppress the opportunity attack, leaving the reaction intact");
        }
        if (player.getHealth() != before) {
            helper.fail("a suppressed opportunity attack must not damage the mover");
        }
        helper.succeed();
    }

    public static void coverOffIgnoresWalls(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DISABLED);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        placeWall(helper, TOTAL_COVER_HEIGHT);
        AttackResult result = driveAttack(helper, player, husk, 15);
        if (result.defenderAcBonus() != 0) {
            helper.fail("cover disabled must ignore the wall entirely but gave +" + result.defenderAcBonus());
        }
        if (result.armorClass() != result.baseArmorClass()) {
            helper.fail("cover disabled must leave the effective AC at the base AC");
        }
        helper.succeed();
    }

    public static void buildingSpendsMovementAndBlocksWhenExhausted(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DEFAULT);
        Player player = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, player);
        if (!BlockPlacement.allowsPlacement(helper.getLevel(), player)) {
            helper.fail("the first placement with a full budget must be allowed");
        }
        if (Math.abs(encounter.budget().movementRemaining() - 5.0) > 1.0e-6) {
            helper.fail("placing a block must spend one block of movement but left "
                    + encounter.budget().movementRemaining());
        }
        for (int i = 0; i < 5; i++) {
            BlockPlacement.allowsPlacement(helper.getLevel(), player);
        }
        if (!encounter.budget().movementExhausted()) {
            helper.fail("six placements must exhaust the six-block budget");
        }
        if (BlockPlacement.allowsPlacement(helper.getLevel(), player)) {
            helper.fail("placement with no movement left must be prevented");
        }
        helper.succeed();
    }

    public static void buildingRulesRespectToggleTurnAndMembership(GameTestHelper helper) {
        prepare(helper, ACTIONS, COVER_DEFAULT);
        Player participant = spawnAttacker(helper, 1);
        Husk husk = spawnTarget(helper, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(participant, husk));
        ScenarioSupport.formEncounter(helper, participant, PLAYER_FIRST, husk);
        Encounter encounter = encounterOf(helper, participant);
        BlockPlacement.allowsPlacement(helper.getLevel(), participant);
        double established = encounter.budget().movementRemaining();

        InitiativeConfig.overrideCoverForTesting(COVER_BUILD_FREE);
        if (!BlockPlacement.allowsPlacement(helper.getLevel(), participant)) {
            helper.fail("with the cost toggled off placement must always be allowed");
        }
        if (Math.abs(encounter.budget().movementRemaining() - established) > 1.0e-6) {
            helper.fail("free placement must not spend movement");
        }

        InitiativeConfig.overrideCoverForTesting(COVER_DEFAULT);
        encounter.turnOrder().endTurn();
        if (!BlockPlacement.allowsPlacement(helper.getLevel(), participant)) {
            helper.fail("placing off your turn must be left untouched (allowed)");
        }
        if (Math.abs(encounter.budget().movementRemaining() - established) > 1.0e-6) {
            helper.fail("placing off your turn must not touch the acting participant's budget");
        }

        Player outsider = ScenarioSupport.spawnPlayer(helper, 20, 20);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(outsider));
        if (!BlockPlacement.allowsPlacement(helper.getLevel(), outsider)) {
            helper.fail("a non-participant's placement must be left untouched (allowed)");
        }
        helper.succeed();
    }

    private static AttackResult driveAttack(GameTestHelper helper, Player player, Husk husk, int natural) {
        ScenarioSupport.forceD20Faces(natural);
        try {
            AttackAttempt attempt = ActionEconomy.attack(helper.getLevel(), player, husk);
            if (attempt.status() != AttackStatus.PERFORMED) {
                helper.fail("the attack must be performed but was " + attempt.status());
            }
            return attempt.result().orElseThrow();
        } finally {
            RollService.resetRoller();
        }
    }

    private static final int FEET_Y = 2;

    private static final int WALL_X = 5;
    private static final int WALL_MIN_Z = 2;
    private static final int WALL_MAX_Z = 4;
    private static final int HALF_COVER_HEIGHT = 1;
    private static final int TOTAL_COVER_HEIGHT = 2;

    private static Player spawnAttacker(GameTestHelper helper, double x) {
        Player player = ScenarioSupport.spawnPlayer(helper, x, 3.5);
        lift(helper, player);
        return player;
    }

    private static Husk spawnTarget(GameTestHelper helper, int blockX) {
        Husk husk = ScenarioSupport.spawnHusk(helper, blockX, 3);
        lift(helper, husk);
        return husk;
    }

    private static void lift(GameTestHelper helper, LivingEntity entity) {
        double feetY = helper.absoluteVec(new Vec3(0, FEET_Y, 0)).y;
        entity.moveTo(entity.getX(), feetY, entity.getZ(), entity.getYRot(), entity.getXRot());
    }

    private static void placeWall(GameTestHelper helper, int height) {
        fillWallZone(helper, height, Blocks.STONE);
    }

    private static void clearWallZone(GameTestHelper helper) {
        fillWallZone(helper, TOTAL_COVER_HEIGHT, Blocks.AIR);
    }

    private static void fillWallZone(GameTestHelper helper, int height, Block block) {
        for (int z = WALL_MIN_Z; z <= WALL_MAX_Z; z++) {
            for (int y = FEET_Y; y < FEET_Y + height; y++) {
                helper.setBlock(new BlockPos(WALL_X, y, z), block);
            }
        }
    }

    private static void prepare(GameTestHelper helper, ActionConfig actions, CoverConfig cover) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(TURNS);
        InitiativeConfig.overrideActionsForTesting(actions);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        InitiativeConfig.overrideCoverForTesting(cover);
        clearWallZone(helper);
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
