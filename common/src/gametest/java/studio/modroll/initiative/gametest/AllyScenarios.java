package studio.modroll.initiative.gametest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import studio.modroll.critfall.api.RollService;
import studio.modroll.initiative.api.Encounters;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.TurnOrder;

public final class AllyScenarios {

    private static final EncounterConfig ALLIES = TestConfigs.encounters()
            .with("end_when_all_hidden", false)
            .with("trigger_radius", 6.0)
            .build();
    private static final EncounterConfig NO_ALLIES = TestConfigs.encounters()
            .with("end_when_all_hidden", false)
            .with("trigger_radius", 6.0)
            .with("allies_join", false)
            .build();
    private static final TurnConfig TURNS = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 40)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final List<Integer> PLAYER_FIRST = List.of(20, 5);
    private static final String OWNER_TAG = "initiative_test_owner.";

    static {
        Encounters.allies(mob -> mob.getTags().stream()
                .filter(tag -> tag.startsWith(OWNER_TAG))
                .map(tag -> UUID.fromString(tag.substring(OWNER_TAG.length())))
                .findFirst());
    }

    private AllyScenarios() {}

    public static void aTamedWolfBitesOnlyOnItsTurn(GameTestHelper helper) {
        Player player = begin(helper, ALLIES);
        Husk husk = toughHusk(helper);
        Wolf wolf = wolf(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, wolf));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        wolf.setTarget(husk);
        ScenarioSupport.forceCountedDice(true);
        float[] health = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> requireOrder(helper, player, wolf, husk))
                .thenExecute(() -> health[0] = husk.getHealth())
                .thenExecuteFor(60, () -> {
                    if (husk.getHealth() < health[0]) {
                        helper.fail("the wolf must wait while it is its owner's turn");
                    }
                })
                .thenExecute(() -> {
                    order(helper, player).endTurn();
                })
                .thenWaitUntil(() -> {
                    if (order(helper, player).round() < 2) {
                        helper.fail("waiting for the next round");
                    }
                })
                .thenExecute(() -> {
                    if (husk.getHealth() >= health[0]) {
                        helper.fail("the wolf must bite on its own turn");
                    }
                    health[0] = husk.getHealth();
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    if (husk.getHealth() < health[0]) {
                        helper.fail("the wolf must wait again in the next round");
                    }
                })
                .thenSucceed();
    }

    public static void anAllyThatIsGoneLeavesTheFight(GameTestHelper helper) {
        Player player = begin(helper, ALLIES);
        Husk husk = toughHusk(helper);
        Wolf dying = wolf(helper, player);
        Wolf leaving = wolf(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, dying, leaving));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        dying.setTarget(husk);
        leaving.setTarget(husk);
        helper.startSequence()
                .thenWaitUntil(() -> requireSize(helper, player, 4))
                .thenExecute(() -> {
                    dying.kill();
                    leaving.discard();
                })
                .thenIdle(2)
                .thenExecute(() -> requireOrder(helper, player, husk))
                .thenSucceed();
    }

    public static void anAllyKeepsNoFightGoing(GameTestHelper helper) {
        Player player = begin(helper, ALLIES);
        Husk husk = toughHusk(helper);
        Wolf wolf = wolf(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, wolf));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        wolf.setTarget(husk);
        helper.startSequence()
                .thenWaitUntil(() -> requireSize(helper, player, 3))
                .thenExecute(player::discard)
                .thenIdle(2)
                .thenExecute(() -> {
                    if (Encounters.inFight(husk) || Encounters.inFight(wolf)) {
                        helper.fail("the fight must end with its last player");
                    }
                })
                .thenSucceed();
    }

    public static void aCreatureAnotherModOwnsJoins(GameTestHelper helper) {
        Player player = begin(helper, ALLIES);
        Husk husk = toughHusk(helper);
        Mob golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(3, 1, 4));
        golem.addTag(OWNER_TAG + player.getUUID());
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, golem));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        golem.setTarget(husk);
        helper.startSequence()
                .thenWaitUntil(() -> requireOrder(helper, player, golem, husk))
                .thenSucceed();
    }

    public static void aHitFromAnAllyOutsideTheFightBringsItIn(GameTestHelper helper) {
        Player player = begin(helper, ALLIES);
        Husk husk = toughHusk(helper);
        Wolf wolf = wolf(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, wolf));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        float health = husk.getHealth();
        husk.invulnerableTime = 0;
        wolf.doHurtTarget(husk);
        if (husk.getHealth() < health) {
            helper.fail("a hit that brings an ally in must do no damage");
        }
        requireOrder(helper, player, wolf, husk);
        helper.succeed();
    }

    public static void withTheToggleOffPetsStayInRealTime(GameTestHelper helper) {
        Player player = begin(helper, NO_ALLIES);
        Husk husk = toughHusk(helper);
        Wolf wolf = wolf(helper, player);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk, wolf));
        ScenarioSupport.formEncounter(helper, player, PLAYER_FIRST, husk);
        wolf.setTarget(husk);
        helper.startSequence()
                .thenIdle(10)
                .thenExecute(() -> requireOrder(helper, player, husk))
                .thenSucceed();
    }

    private static Player begin(GameTestHelper helper, EncounterConfig encounters) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(encounters);
        InitiativeConfig.overrideTurnsForTesting(TURNS);
        InitiativeConfig.overrideActionsForTesting(TestConfigs.actions().build());
        InitiativeConfig.overrideCoverForTesting(ScenarioSupport.COVER_OFF);
        InitiativeConfig.overrideRollAnimationForTesting(ScenarioSupport.ANIMATION_ON);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        InitiativeConfig.overrideChecksForTesting(ScenarioSupport.CHECKS_OFF);
        ScenarioSupport.discardLeftoverMobsNearby(helper);
        return ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
    }

    private static Husk toughHusk(GameTestHelper helper) {
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 3);
        // Without AI it would float a block above the wolf's reach.
        husk.setPos(husk.position().subtract(0, 1, 0));
        husk.setPersistenceRequired();
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        husk.setHealth(500);
        return husk;
    }

    private static Wolf wolf(GameTestHelper helper, Player owner) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(3, 1, 4));
        wolf.tame(owner);
        return wolf;
    }

    private static Optional<Encounter> encounter(GameTestHelper helper, Player player) {
        return EncounterManager.encounterContaining(helper.getLevel(), player.getUUID());
    }

    private static TurnOrder order(GameTestHelper helper, Player player) {
        return encounter(helper, player)
                .map(Encounter::turnOrder)
                .orElseThrow(() -> new IllegalStateException("the fight is over"));
    }

    private static void requireSize(GameTestHelper helper, Player player, int size) {
        int participants = encounter(helper, player)
                .map(fight -> fight.participants().size())
                .orElse(0);
        if (participants != size) {
            helper.fail("the fight must have " + size + " participants, not " + participants);
        }
    }

    private static void requireOrder(GameTestHelper helper, LivingEntity... expected) {
        List<UUID> order = encounter(helper, (Player) expected[0]).stream()
                .flatMap(fight -> fight.turnOrder().order().stream())
                .map(entry -> entry.participant())
                .toList();
        if (!order.equals(List.of(expected).stream().map(LivingEntity::getUUID).toList())) {
            helper.fail("the turn order must be " + List.of(expected) + ", not " + order);
        }
    }

    private static void cleanUp(LivingEntity... entities) {
        RollService.resetRoller();
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
