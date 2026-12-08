package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.ActionUiScenarios;

public class ActionUiGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiBar")
    public void barMirrorsTheRegistryForTheActingPlayer(GameTestHelper helper) {
        ActionUiScenarios.barMirrorsTheRegistryForTheActingPlayer(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiSpent")
    public void spendingTheActionGreysTheActionsItPaysFor(GameTestHelper helper) {
        ActionUiScenarios.spendingTheActionGreysTheActionsItPaysFor(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiDisabledAction")
    public void disabledActionLeavesTheBarEntirely(GameTestHelper helper) {
        ActionUiScenarios.disabledActionLeavesTheBarEntirely(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiReach")
    public void reachDecidesWhichTargetsAButtonOffers(GameTestHelper helper) {
        ActionUiScenarios.reachDecidesWhichTargetsAButtonOffers(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiNoTarget")
    public void anActionWithNoTargetInReachIsGreyed(GameTestHelper helper) {
        ActionUiScenarios.anActionWithNoTargetInReachIsGreyed(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiExternal")
    public void externalActionRunsThroughTheClickPath(GameTestHelper helper) {
        ActionUiScenarios.externalActionRunsThroughTheClickPath(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiParity")
    public void clickAndCommandShareTheGate(GameTestHelper helper) {
        ActionUiScenarios.clickAndCommandShareTheGate(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiEndTurn")
    public void endTurnButtonEndsTheTurn(GameTestHelper helper) {
        ActionUiScenarios.endTurnButtonEndsTheTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiNoAutoEnd")
    public void aSpentActionNoLongerEndsThePlayersTurn(GameTestHelper helper) {
        ActionUiScenarios.aSpentActionNoLongerEndsThePlayersTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiBudget")
    public void budgetAndClockTrackTheTurn(GameTestHelper helper) {
        ActionUiScenarios.budgetAndClockTrackTheTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiWaiting")
    public void aWaitingPlayerGetsNoBar(GameTestHelper helper) {
        ActionUiScenarios.aWaitingPlayerGetsNoBar(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "uiOff")
    public void disabledUiSendsNothingAndRefusesClicks(GameTestHelper helper) {
        ActionUiScenarios.disabledUiSendsNothingAndRefusesClicks(helper);
    }
}
