package studio.modroll.initiative.gametest;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.TurnOrder;

/** Uses vindicators, since undead shrug off poison, and ends every turn by hand. */
public final class EffectRoundScenarios {

    private static final EncounterConfig TIGHT_BUBBLE = TestConfigs.encounters()
            .with("trigger_on_provoked_neutral", false)
            .with("trigger_radius", 1.0)
            .with("leave_radius", 8.0)
            .build();
    private static final int ROUND_TICKS = 120;
    private static final TurnConfig EFFECTS_IN_ROUNDS = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 1000)
            .with("freeze_enabled", false)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .with("effects_in_rounds", true)
            .with("effect_round_ticks", ROUND_TICKS)
            .build();
    private static final int POISON_TICKS = 1000;
    /** Ends inside the creature's second turn. */
    private static final int WEAKNESS_TICKS = ROUND_TICKS + 10;
    /** Real time poison lands every 25 ticks, so twice at least in this wait. */
    private static final int WAIT_TICKS = 60;

    private EffectRoundScenarios() {}

    public static void effectsLandOnceARoundAtTheStartOfTheCreaturesTurn(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Vindicator fighter = spawnVindicator(helper, 3, 3);
        Vindicator bystander = spawnVindicator(helper, 1, 4);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, fighter, bystander));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), fighter);
        float[] fighterHealth = new float[1];
        float[] bystanderHealth = new float[1];
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    requireCurrent(helper, player, player);
                    fighter.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS));
                    fighter.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS));
                    bystander.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS));
                    fighterHealth[0] = fighter.getHealth();
                    bystanderHealth[0] = bystander.getHealth();
                })
                .thenExecuteAfter(WAIT_TICKS, () -> {
                    requireHealth(helper, fighter, fighterHealth[0], "poison must not land off the creature's turn");
                    requireDuration(helper, fighter, MobEffects.POISON, POISON_TICKS, "off the creature's turn");
                    requireDuration(helper, fighter, MobEffects.WEAKNESS, WEAKNESS_TICKS, "off the creature's turn");
                    if (bystander.getHealth() > bystanderHealth[0] - 2) {
                        helper.fail("outside a fight poison must land in real time");
                    }
                    turnOrder(helper, player).endTurn();
                })
                .thenExecuteAfter(2, () -> {
                    requireCurrent(helper, player, fighter);
                    requireHealth(
                            helper,
                            fighter,
                            fighterHealth[0] - 1,
                            "poison must land once as the creature's turn starts");
                    requireDuration(
                            helper, fighter, MobEffects.POISON, POISON_TICKS - ROUND_TICKS, "after one of its turns");
                    requireDuration(
                            helper,
                            fighter,
                            MobEffects.WEAKNESS,
                            WEAKNESS_TICKS - ROUND_TICKS,
                            "after one of its turns");
                })
                .thenExecuteAfter(WAIT_TICKS, () -> {
                    requireHealth(
                            helper,
                            fighter,
                            fighterHealth[0] - 1,
                            "poison must not land again during the creature's turn");
                    turnOrder(helper, player).endTurn();
                })
                .thenExecuteAfter(2, () -> turnOrder(helper, player).endTurn())
                .thenExecuteAfter(2, () -> {
                    requireCurrent(helper, player, fighter);
                    requireHealth(helper, fighter, fighterHealth[0] - 2, "poison must land once a round");
                    requireDuration(
                            helper,
                            fighter,
                            MobEffects.POISON,
                            POISON_TICKS - 2 * ROUND_TICKS,
                            "after two of its turns");
                    if (fighter.hasEffect(MobEffects.WEAKNESS)) {
                        helper.fail("an effect must end on the turn its rounds run out");
                    }
                })
                .thenSucceed();
    }

    private static Vindicator spawnVindicator(GameTestHelper helper, int x, int z) {
        Vindicator vindicator = helper.spawn(EntityType.VINDICATOR, new BlockPos(x, 1, z));
        vindicator.setNoAi(true);
        return vindicator;
    }

    private static void requireHealth(GameTestHelper helper, LivingEntity entity, float expected, String why) {
        if (entity.getHealth() != expected) {
            helper.fail(why + ": health " + entity.getHealth() + ", expected " + expected);
        }
    }

    private static void requireDuration(
            GameTestHelper helper, LivingEntity entity, Holder<MobEffect> effect, int expected, String when) {
        MobEffectInstance instance = entity.getEffect(effect);
        if (instance == null || instance.getDuration() != expected) {
            helper.fail("an effect must have " + expected + " ticks left " + when + " but had "
                    + (instance == null ? "none" : instance.getDuration()));
        }
    }

    private static void prepare(GameTestHelper helper) {
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(EFFECTS_IN_ROUNDS);
        InitiativeConfig.overrideActionsForTesting(ScenarioSupport.ACTIONS_OFF);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        ScenarioSupport.discardLeftoverHostilesNearby(helper);
    }

    private static TurnOrder turnOrder(GameTestHelper helper, Player player) {
        return EncounterManager.encounterContaining(helper.getLevel(), player.getUUID())
                .orElseThrow(() -> new IllegalStateException("the fight must have formed"))
                .turnOrder();
    }

    private static void requireCurrent(GameTestHelper helper, Player player, LivingEntity expected) {
        UUID current = turnOrder(helper, player).currentTurn().orElse(null);
        if (!expected.getUUID().equals(current)) {
            helper.fail("the turn must be " + expected.getName().getString() + "'s");
        }
    }

    private static void cleanUp(LivingEntity... entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
