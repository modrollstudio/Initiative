package studio.modroll.initiative.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.AttackContext;
import studio.modroll.critfall.api.HazardSave;
import studio.modroll.critfall.api.ModifierProvider;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.dice.RollMode;
import studio.modroll.initiative.action.ActionEconomy;
import studio.modroll.initiative.action.BuiltinActions;
import studio.modroll.initiative.api.Action;
import studio.modroll.initiative.api.ActionCost;
import studio.modroll.initiative.api.ActionRegistry;
import studio.modroll.initiative.api.ActionRequest;
import studio.modroll.initiative.api.ActionResult;
import studio.modroll.initiative.api.ActionStatus;
import studio.modroll.initiative.api.ActionTargeting;
import studio.modroll.initiative.api.Encounters;
import studio.modroll.initiative.api.Turns;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.ui.ActionUiSnapshots;

public final class SpellSupportScenarios {

    private static final ResourceLocation STEP = ResourceLocation.fromNamespaceAndPath("initiativetest", "step");
    private static final ResourceLocation AIM = ResourceLocation.fromNamespaceAndPath("initiativetest", "aim");

    private static final EncounterConfig TIGHT_BUBBLE = TestConfigs.encounters()
            .with("trigger_on_provoked_neutral", false)
            .with("trigger_radius", 1.0)
            .with("leave_radius", 30.0)
            .build();
    private static final TurnConfig LONG_TURNS = TestConfigs.turns()
            .with("turn_timeout_ticks", 1000)
            .with("mob_turn_timeout_ticks", 60)
            .with("freeze_enabled", false)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final ActionConfig ACTIONS =
            TestConfigs.actions().with("movement_budget_blocks", 6.0).build();

    private static final List<String> TURNS = new ArrayList<>();
    private static Vec3 stepTo = Vec3.ZERO;
    private static Optional<AttackContext> prepared = Optional.empty();
    private static final Set<UUID> HASTED = new HashSet<>();
    private static final Set<UUID> SLOWED = new HashSet<>();

    static {
        ActionRegistry.register(Action.builder(STEP)
                .cost(ActionCost.BONUS_ACTION)
                .targeting(ActionTargeting.none())
                .listed(false)
                .effect(context -> {
                    context.teleport(context.actor(), stepTo);
                    return ActionResult.performed();
                })
                .build());
        ActionRegistry.register(Action.builder(AIM)
                .cost(ActionCost.FREE)
                .targeting(ActionTargeting.entity(ActionTargeting.Side.ENEMY))
                .listed(false)
                .effect(context -> {
                    prepared = context.prepareAttack(
                            context.target().orElseThrow(),
                            AttackContext.spell(context.level().damageSources().magic(), ItemStack.EMPTY));
                    return ActionResult.performed();
                })
                .build());
        Turns.onTurnStart(entity -> TURNS.add("start " + entity.getUUID()));
        Turns.onTurnEnd(entity -> TURNS.add("end " + entity.getUUID()));
        Turns.extraAction(entity -> HASTED.contains(entity.getUUID()) ? Set.of(BuiltinActions.DASH) : Set.of());
        Turns.slowed(entity -> SLOWED.contains(entity.getUUID()));
    }

    private SpellSupportScenarios() {}

    public static void anUnlistedActionChecksAndStepsForFree(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        Encounter encounter = encounter(helper, player);
        if (ActionUiSnapshots.build(helper.getLevel(), encounter, player).entries().stream()
                .anyMatch(entry -> entry.id().equals(STEP))) {
            helper.fail("an unlisted action must have no button");
        }
        Vec3 start = player.position();
        Optional<ActionStatus> before = check(helper, player);
        if (before.isPresent() || !player.position().equals(start)) {
            helper.fail("on its turn the check must allow the step and perform nothing, was " + before);
        }
        Optional<ActionStatus> offTurn = check(helper, husk);
        if (offTurn.orElse(null) != ActionStatus.NOT_YOUR_TURN) {
            helper.fail("off its turn the check must refuse, was " + offTurn);
        }
        double movement = ActionEconomy.budgetOf(encounter, player).movementRemaining();
        stepTo = start.add(2, 0, 0);
        ActionStatus stepped = ActionRegistry.invoke(
                        helper.getLevel(), player, STEP, ActionRequest.none(), ActionCost.BONUS_ACTION)
                .status();
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    Vec3 at = player.position();
                    if (stepped != ActionStatus.PERFORMED || Math.hypot(at.x - stepTo.x, at.z - stepTo.z) > 0.01) {
                        helper.fail("the step must take the player there and keep it there, was " + stepped + " at "
                                + at + " for " + stepTo);
                    }
                    double left = ActionEconomy.budgetOf(encounter, player).movementRemaining();
                    if (Math.abs(left - movement) > 0.001) {
                        helper.fail("the step must cost no movement: " + movement + " before, " + left + " after");
                    }
                    if (check(helper, player).orElse(null) != ActionStatus.NO_BONUS_ACTION) {
                        helper.fail("once the bonus action is spent the check must say so");
                    }
                })
                .thenSucceed();
    }

    public static void turnListenersFollowTheTurns(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        Encounter encounter = encounter(helper, player);
        helper.startSequence()
                .thenExecuteAfter(1, () -> {
                    TURNS.clear();
                    encounter.turnOrder().endTurn();
                })
                .thenExecuteAfter(1, () -> {
                    List<String> heard = heard(player.getUUID(), husk.getUUID());
                    List<String> expected = List.of("end " + player.getUUID(), "start " + husk.getUUID());
                    if (!heard.equals(expected)) {
                        helper.fail("expected " + expected + ", heard " + heard);
                    }
                })
                .thenSucceed();
    }

    public static void engageStartsAFight(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        if (Encounters.inFight(player) || Encounters.inFight(husk)) {
            helper.fail("nobody is in a fight yet");
        }
        ScenarioSupport.forceNaturals(helper, List.of(20, 1), () -> Encounters.engage(player, husk));
        if (!Encounters.inFight(player) || !Encounters.inFight(husk)) {
            helper.fail("engaging must start a fight with both in it");
        }
        helper.succeed();
    }

    public static void spendReactionTakesItsReaction(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        if (Encounters.spendReaction(husk)) {
            helper.fail("a creature in no fight has no reaction to spend");
        }
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        Encounter encounter = encounter(helper, player);
        if (!Encounters.spendReaction(husk) || encounter.flags().reactionAvailable(husk.getUUID())) {
            helper.fail("the husk's reaction must be spent");
        }
        if (Encounters.spendReaction(husk)) {
            helper.fail("a spent reaction can't be spent again");
        }
        encounter.flags().beginTurn(husk.getUUID());
        if (!encounter.flags().reactionAvailable(husk.getUUID())) {
            helper.fail("the husk's reaction must come back as its turn starts");
        }
        helper.succeed();
    }

    public static void aPreparedAttackCarriesTheFightsRules(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(1, 20), husk);
        Encounter encounter = encounter(helper, player);
        ActionEconomy.dodge(helper.getLevel(), husk);
        encounter.turnOrder().endTurn();
        prepared = Optional.empty();
        ActionRegistry.invoke(helper.getLevel(), player, AIM, ActionRequest.of(husk));
        RollMode mode = prepared.map(AttackContext::mode).orElse(null);
        if (mode != RollMode.DISADVANTAGE) {
            helper.fail("an attack on a dodging husk must roll with disadvantage, was " + mode);
        }
        helper.succeed();
    }

    public static void anIncapacitatedCreaturePassesItsTurn(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        husk.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 1000));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        Encounter encounter = encounter(helper, player);
        Optional<ActionStatus> reaction = ActionRegistry.check(
                helper.getLevel(), husk, BuiltinActions.OPPORTUNITY_ATTACK, ActionRequest.of(player), null);
        if (reaction.orElse(null) != ActionStatus.NO_REACTION) {
            helper.fail("an incapacitated husk must have no reaction, was " + reaction);
        }
        helper.startSequence()
                .thenExecuteAfter(1, () -> {
                    TURNS.clear();
                    encounter.turnOrder().endTurn();
                })
                .thenExecuteAfter(3, () -> {
                    List<String> heard = heard(player.getUUID(), husk.getUUID());
                    List<String> expected = List.of(
                            "end " + player.getUUID(),
                            "start " + husk.getUUID(),
                            "end " + husk.getUUID(),
                            "start " + player.getUUID());
                    if (!heard.equals(expected)) {
                        helper.fail(
                                "the husk's turn must pass as it starts: expected " + expected + ", heard " + heard);
                    }
                    cleanUp(player, husk);
                })
                .thenSucceed();
    }

    public static void anImmobilizedCreatureHasNoMovementOrDodge(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        ScenarioSupport.formEncounter(helper, player, List.of(1, 20), husk);
        Encounter encounter = encounter(helper, player);
        ActionEconomy.dodge(helper.getLevel(), husk);
        HazardSave trap =
                HazardSave.of("Trap", DamageTypes.CACTUS, ModifierProvider.DEXTERITY_SAVE, 13, HazardSave.NO_DAMAGE);
        RollMode[] modes = new RollMode[3];
        ScenarioSupport.forceNaturals(helper, List.of(5, 15, 5), () -> {
            modes[0] = RollService.performHazardSave(husk, trap).save().roll().mode();
            modes[1] = RollService.performHazardSave(
                            husk,
                            HazardSave.of(
                                    "Gas",
                                    DamageTypes.MAGIC,
                                    ModifierProvider.CONSTITUTION_SAVE,
                                    13,
                                    HazardSave.NO_DAMAGE))
                    .save()
                    .roll()
                    .mode();
        });
        if (modes[0] != RollMode.ADVANTAGE || modes[1] != RollMode.NORMAL) {
            helper.fail("a dodging husk's DEX save must roll with advantage and its CON save without, was " + modes[0]
                    + " and " + modes[1]);
        }
        husk.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1000));
        ScenarioSupport.forceNaturals(
                helper,
                List.of(5),
                () -> modes[2] =
                        RollService.performHazardSave(husk, trap).save().roll().mode());
        if (modes[2] != RollMode.NORMAL) {
            helper.fail("an immobilized husk's Dodge must stop counting, was " + modes[2]);
        }
        player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 1000));
        encounter.turnOrder().endTurn();
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    double movement = ActionEconomy.budgetOf(encounter, player).movementRemaining();
                    if (movement != 0.0) {
                        helper.fail("an immobilized player's turn must have no movement, had " + movement);
                    }
                    cleanUp(player, husk);
                })
                .thenSucceed();
    }

    public static void anExtraActionTakesOnlyItsActions(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        HASTED.add(player.getUUID());
        try {
            ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
            List<ActionStatus> statuses = List.of(
                    invoke(helper, player, BuiltinActions.DASH),
                    invoke(helper, player, BuiltinActions.DODGE),
                    invoke(helper, player, BuiltinActions.DASH),
                    invoke(helper, player, BuiltinActions.DASH));
            List<ActionStatus> expected = List.of(
                    ActionStatus.PERFORMED, ActionStatus.NO_ACTION, ActionStatus.PERFORMED, ActionStatus.NO_ACTION);
            if (!statuses.equals(expected)) {
                helper.fail("expected " + expected + ", was " + statuses);
            }
        } finally {
            HASTED.remove(player.getUUID());
            cleanUp(player, husk);
        }
        helper.succeed();
    }

    public static void aSlowedTurnTakesAnActionOrABonusAction(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1.5, 1.5);
        Husk husk = ScenarioSupport.spawnHusk(helper, 6, 6);
        SLOWED.add(player.getUUID());
        try {
            ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
            ActionStatus dashed = invoke(helper, player, BuiltinActions.DASH);
            Optional<ActionStatus> bonus = check(helper, player);
            Optional<ActionStatus> reaction = ActionRegistry.check(
                    helper.getLevel(), player, BuiltinActions.OPPORTUNITY_ATTACK, ActionRequest.of(husk), null);
            if (dashed != ActionStatus.PERFORMED
                    || bonus.orElse(null) != ActionStatus.NO_BONUS_ACTION
                    || reaction.orElse(null) != ActionStatus.NO_REACTION) {
                helper.fail("a slowed player's Dash must take its bonus action and it has no reaction, was " + dashed
                        + ", " + bonus + ", " + reaction);
            }
        } finally {
            SLOWED.remove(player.getUUID());
            cleanUp(player, husk);
        }
        helper.succeed();
    }

    private static ActionStatus invoke(GameTestHelper helper, Player player, ResourceLocation id) {
        return ActionRegistry.invoke(helper.getLevel(), player, id, ActionRequest.none())
                .status();
    }

    private static Optional<ActionStatus> check(GameTestHelper helper, LivingEntity actor) {
        return ActionRegistry.check(helper.getLevel(), actor, STEP, ActionRequest.none(), ActionCost.BONUS_ACTION);
    }

    private static List<String> heard(UUID... participants) {
        List<String> ours = new ArrayList<>();
        for (String line : TURNS) {
            for (UUID participant : participants) {
                if (line.endsWith(participant.toString())) {
                    ours.add(line);
                }
            }
        }
        return ours;
    }

    private static Encounter encounter(GameTestHelper helper, Player player) {
        return EncounterManager.encounterContaining(helper.getLevel(), player.getUUID())
                .orElseThrow();
    }

    private static void prepare(GameTestHelper helper) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(LONG_TURNS);
        InitiativeConfig.overrideActionsForTesting(ACTIONS);
        InitiativeConfig.overrideGrappleForTesting(ScenarioSupport.GRAPPLE_DEFAULT);
        InitiativeConfig.overrideCoverForTesting(ScenarioSupport.COVER_OFF);
        InitiativeConfig.overrideChecksForTesting(ScenarioSupport.CHECKS_OFF);
        ScenarioSupport.discardLeftoverHostilesNearby(helper);
    }

    private static void cleanUp(LivingEntity... entities) {
        for (LivingEntity entity : entities) {
            entity.discard();
        }
    }
}
