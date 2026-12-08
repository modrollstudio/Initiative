package studio.modroll.initiative.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import studio.modroll.critfall.api.RollService;
import studio.modroll.initiative.action.ActionEconomy;
import studio.modroll.initiative.action.BuiltinActions;
import studio.modroll.initiative.api.ActionRegistry;
import studio.modroll.initiative.api.ActionRequest;
import studio.modroll.initiative.api.ActionStatus;
import studio.modroll.initiative.api.Turns;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.EncounterConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.TurnOrder;

public final class TurnHoldScenarios {

    private static final EncounterConfig TIGHT_BUBBLE = TestConfigs.encounters()
            .with("trigger_on_provoked_neutral", false)
            .with("trigger_radius", 1.0)
            .with("leave_radius", 30.0)
            .build();
    private static final TurnConfig QUICK_TURNS = TestConfigs.turns()
            .with("turn_timeout_ticks", 2)
            .with("mob_turn_timeout_ticks", 2)
            .with("freeze_enabled", false)
            .with("acting_marker_enabled", false)
            .with("restrict_players_off_turn", false)
            .build();
    private static final ActionConfig ACTIONS =
            TestConfigs.actions().with("movement_budget_blocks", 6.0).build();

    private TurnHoldScenarios() {}

    public static void aHeldFightWaitsForTheHit(GameTestHelper helper) {
        prepare(helper);
        Player player = ScenarioSupport.spawnPlayer(helper, 1, 1);
        Husk husk = ScenarioSupport.spawnHusk(helper, 3, 3);
        ScenarioSupport.cleanUpWhenDone(helper, () -> cleanUp(player, husk));
        ScenarioSupport.formEncounter(helper, player, List.of(20, 1), husk);
        TurnOrder order = EncounterManager.encounterContaining(helper.getLevel(), player.getUUID())
                .orElseThrow()
                .turnOrder();
        boolean[] landed = {false};
        Turns.holdUntil(player, () -> landed[0]);
        ActionStatus endTurn = ActionRegistry.invoke(
                        helper.getLevel(), player, BuiltinActions.END_TURN, ActionRequest.none())
                .status();
        if (endTurn != ActionStatus.WAITING) {
            helper.fail("End Turn must wait for the hit, was " + endTurn);
        }
        if (ActionEconomy.dodge(helper.getLevel(), player) != ActionEconomy.ActionOutcome.WAITING) {
            helper.fail("an action must wait for the hit");
        }
        helper.startSequence()
                .thenExecuteAfter(6, () -> {
                    requireCurrent(helper, order, player, "a held turn past its timeout");
                    landed[0] = true;
                })
                .thenExecuteAfter(6, () -> {
                    if (order.round() == 1 && order.currentTurn().orElseThrow().equals(player.getUUID())) {
                        helper.fail("once the hit lands, the timeout must end the turn again");
                    }
                })
                .thenSucceed();
    }

    private static void requireCurrent(GameTestHelper helper, TurnOrder order, LivingEntity expected, String what) {
        if (!order.currentTurn().orElseThrow().equals(expected.getUUID())) {
            helper.fail(what + " must still be " + expected.getName().getString() + "'s");
        }
    }

    private static void prepare(GameTestHelper helper) {
        RollService.resetRoller();
        InitiativeConfig.overrideEncountersForTesting(TIGHT_BUBBLE);
        InitiativeConfig.overrideTurnsForTesting(QUICK_TURNS);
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
