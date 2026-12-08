package studio.modroll.initiative.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import studio.modroll.critfall.api.RollService;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.AiFreeze;

public final class RangedScenarios {

    private static final EncounterConfig OUT_OF_REACH = TestConfigs.encounters()
            .with("trigger_radius", 4.0)
            .with("leave_radius", 5.0)
            .build();
    private static final EncounterConfig HOLD_OFF = TestConfigs.encounters()
            .with("hold_ranged_attackers", false)
            .with("trigger_radius", 4.0)
            .with("leave_radius", 5.0)
            .build();
    private static final EncounterConfig TWO_BUBBLES = TestConfigs.encounters()
            .with("trigger_radius", 1.0)
            .with("leave_radius", 30.0)
            .build();
    private static final TurnConfig TURNS = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 1000)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final ActionConfig ACTIONS = TestConfigs.actions()
            .with("movement_budget_blocks", 6.0)
            .with("end_turn_when_spent", true)
            .with("hide_observer_perception_bonus", 10)
            .build();

    private static final List<Integer> PLAYER_FIRST = List.of(20, 1);

    private static final List<Integer> SHOOTER_LAST = List.of(1);

    private static final int SETTLE_TICKS = 3;

    private RangedScenarios() {}

    public static void aRangedHitFromOutsideBindsTheShooterToTheTurnOrder(GameTestHelper helper) {
        prepare(helper, OUT_OF_REACH);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Skeleton shooter = spawnShooter(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, shooter));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter running = encounterOf(helper, player);
        float[] health = new float[1];
        shoot(helper, shooter, player);
        if (!running.contains(shooter.getUUID())) {
            helper.fail("an arrow that reached a participant must pull its shooter into the fight");
        }
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    if (!encounterOf(helper, shooter).contains(player.getUUID())) {
                        helper.fail("the shooter must still be in the fight it shot into");
                    }
                    if (!RollService.isSuppressed(shooter)) {
                        helper.fail("the shooter must carry the suppression flag like any participant");
                    }
                    if (!AiFreeze.isFrozen(shooter.getUUID())) {
                        helper.fail("the shooter must be frozen off-turn like any participant");
                    }
                    health[0] = player.getHealth();
                    shootWithoutJoining(helper, shooter, player);
                })
                .thenExecuteAfter(1, () -> {
                    if (player.getHealth() < health[0]) {
                        helper.fail("a participant's arrow must not land in real time off its turn");
                    }
                })
                .thenSucceed();
    }

    public static void theShooterJoinsTheFightItShotInto(GameTestHelper helper) {
        prepare(helper, OUT_OF_REACH);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Skeleton shooter = spawnShooter(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, shooter));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter running = encounterOf(helper, player);
        shoot(helper, shooter, player);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    if (encounterOf(helper, shooter) != running) {
                        helper.fail("the shooter must join the running fight, not open a second one");
                    }
                    requireEncounterCount(helper, 1);
                })
                .thenSucceed();
    }

    public static void aShooterInAnotherFightStaysThere(GameTestHelper helper) {
        prepare(helper, TWO_BUBBLES);
        Player sniped = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Player busy = ScenarioSupport.spawnPlayer(helper, 1, 9);
        Skeleton shooter = spawnShooter(helper, sniped);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(sniped, husk, busy, shooter));
        ScenarioSupport.formEncounter(helper, sniped, PLAYER_FIRST, husk);
        ScenarioSupport.formEncounter(helper, busy, PLAYER_FIRST, shooter);
        Encounter here = encounterOf(helper, sniped);
        Encounter there = encounterOf(helper, busy);
        shootWithoutJoining(helper, shooter, sniped);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    if (encounterOf(helper, shooter) != there) {
                        helper.fail("a shooter already in a fight must not be dragged into another");
                    }
                    if (here.contains(shooter.getUUID()) || there.contains(sniped.getUUID())) {
                        helper.fail("neither fight may end up holding the other's participants");
                    }
                    requireEncounterCount(helper, 2);
                })
                .thenSucceed();
    }

    public static void anArrowWithNoLivingShooterAddsNothing(GameTestHelper helper) {
        prepare(helper, OUT_OF_REACH);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Skeleton shooter = spawnShooter(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, shooter));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter running = encounterOf(helper, player);
        hurtWithArrow(helper, player, arrow(helper, shooter), null);
        if (running.contains(shooter.getUUID())) {
            helper.fail("an ownerless arrow must not pull anybody in");
        }
        shooter.kill();
        helper.startSequence()
                .thenExecuteAfter(1, () -> {
                    hurtWithArrow(helper, player, arrow(helper, shooter), shooter);
                    if (running.contains(shooter.getUUID())) {
                        helper.fail("a dead shooter must not become a participant");
                    }
                    requireEncounterCount(helper, 1);
                })
                .thenSucceed();
    }

    public static void aPlayersArrowIntoAPlayerFormsNoHostile(GameTestHelper helper) {
        prepare(helper, OUT_OF_REACH);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Player rival = ScenarioSupport.spawnPlayer(helper, 2, 9);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, rival));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        Encounter running = encounterOf(helper, player);
        hurtWithArrow(helper, player, arrow(helper, rival), rival);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    if (running.contains(rival.getUUID())) {
                        helper.fail("a player's arrow must not make the shooter a participant");
                    }
                    if (EncounterManager.encounterContaining(helper.getLevel(), rival.getUUID())
                            .isPresent()) {
                        helper.fail("PvP must not put the shooting player in any fight");
                    }
                    requireEncounterCount(helper, 1);
                })
                .thenSucceed();
    }

    public static void aShooterThatLosesItsTargetLeaves(GameTestHelper helper) {
        prepare(helper, OUT_OF_REACH);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Skeleton shooter = spawnShooter(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, shooter));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        shoot(helper, shooter, player);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    encounterOf(helper, shooter);
                    shooter.setTarget(null);
                })
                .thenExecuteAfter(2, () -> {
                    if (EncounterManager.encounterContaining(helper.getLevel(), shooter.getUUID())
                            .isPresent()) {
                        helper.fail("a shooter with nobody in its sights must fall back out of the fight");
                    }
                    if (RollService.isSuppressed(shooter) || AiFreeze.isFrozen(shooter.getUUID())) {
                        helper.fail("leaving must release the suppression flag and thaw the AI");
                    }
                })
                .thenSucceed();
    }

    public static void disabledFlagLeavesTheShooterToTheLeaveRadius(GameTestHelper helper) {
        prepare(helper, HOLD_OFF);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 2, 2);
        Skeleton shooter = spawnShooter(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, shooter));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        shoot(helper, shooter, player);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> {
                    if (EncounterManager.encounterContaining(helper.getLevel(), shooter.getUUID())
                            .isPresent()) {
                        helper.fail("with the flag off the leave radius must drop the shooter again");
                    }
                    if (RollService.isSuppressed(shooter) || AiFreeze.isFrozen(shooter.getUUID())) {
                        helper.fail("nothing of the shooter may outlive the flag being off");
                    }
                })
                .thenSucceed();
    }

    private static void shoot(GameTestHelper helper, Skeleton shooter, Player target) {
        ScenarioSupport.forceNaturals(helper, SHOOTER_LAST, () -> shootWithoutJoining(helper, shooter, target));
    }

    private static void shootWithoutJoining(GameTestHelper helper, Skeleton shooter, Player target) {
        hurtWithArrow(helper, target, arrow(helper, shooter), shooter);
    }

    private static void hurtWithArrow(GameTestHelper helper, Player target, AbstractArrow arrow, LivingEntity shooter) {
        target.invulnerableTime = 0;
        target.hurt(helper.getLevel().damageSources().arrow(arrow, shooter), 1.0f);
        arrow.discard();
    }

    private static AbstractArrow arrow(GameTestHelper helper, LivingEntity shooter) {
        Arrow arrow = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), null);
        arrow.setPos(shooter.getX(), shooter.getY(), shooter.getZ());
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    private static Skeleton spawnShooter(GameTestHelper helper, Player target) {
        Skeleton shooter = helper.spawn(EntityType.SKELETON, new BlockPos(2, 1, 10));
        shooter.setNoAi(true);
        shooter.setTarget(target);
        return shooter;
    }

    private static Encounter encounterOf(GameTestHelper helper, LivingEntity entity) {
        Encounter encounter = EncounterManager.encounterContaining(helper.getLevel(), entity.getUUID())
                .orElse(null);
        if (encounter == null) {
            helper.fail(entity.getName().getString() + " must be in an encounter for the scenario to continue");
        }
        return encounter;
    }

    private static void requireEncounterCount(GameTestHelper helper, int expected) {
        List<Encounter> encounters = EncounterManager.encounters(helper.getLevel());
        if (encounters.size() != expected) {
            helper.fail("the level must hold " + expected + " encounter(s) but held " + encounters.size());
        }
    }

    private static void prepare(GameTestHelper helper, EncounterConfig encounters) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(encounters);
        InitiativeConfig.overrideTurnsForTesting(TURNS);
        InitiativeConfig.overrideActionsForTesting(ACTIONS);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        InitiativeConfig.overrideCoverForTesting(ScenarioSupport.COVER_OFF);
        ScenarioSupport.discardLeftoverMobsNearby(helper);
    }

    private static void cleanUp(LivingEntity... entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
