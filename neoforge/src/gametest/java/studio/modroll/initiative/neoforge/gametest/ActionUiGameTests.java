package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.ActionUiScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class ActionUiGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "uiBar")
    public void barMirrorsTheRegistryForTheActingPlayer(GameTestHelper helper) {
        ActionUiScenarios.barMirrorsTheRegistryForTheActingPlayer(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiSpent")
    public void spendingTheActionGreysTheActionsItPaysFor(GameTestHelper helper) {
        ActionUiScenarios.spendingTheActionGreysTheActionsItPaysFor(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiDisabledAction")
    public void disabledActionLeavesTheBarEntirely(GameTestHelper helper) {
        ActionUiScenarios.disabledActionLeavesTheBarEntirely(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiReach")
    public void reachDecidesWhichTargetsAButtonOffers(GameTestHelper helper) {
        ActionUiScenarios.reachDecidesWhichTargetsAButtonOffers(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiNoTarget")
    public void anActionWithNoTargetInReachIsGreyed(GameTestHelper helper) {
        ActionUiScenarios.anActionWithNoTargetInReachIsGreyed(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiExternal")
    public void externalActionRunsThroughTheClickPath(GameTestHelper helper) {
        ActionUiScenarios.externalActionRunsThroughTheClickPath(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiParity")
    public void clickAndCommandShareTheGate(GameTestHelper helper) {
        ActionUiScenarios.clickAndCommandShareTheGate(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiEndTurn")
    public void endTurnButtonEndsTheTurn(GameTestHelper helper) {
        ActionUiScenarios.endTurnButtonEndsTheTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiNoAutoEnd")
    public void aSpentActionNoLongerEndsThePlayersTurn(GameTestHelper helper) {
        ActionUiScenarios.aSpentActionNoLongerEndsThePlayersTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiBudget")
    public void budgetAndClockTrackTheTurn(GameTestHelper helper) {
        ActionUiScenarios.budgetAndClockTrackTheTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiWaiting")
    public void aWaitingPlayerGetsNoBar(GameTestHelper helper) {
        ActionUiScenarios.aWaitingPlayerGetsNoBar(helper);
    }

    @GameTest(template = TEMPLATE, batch = "uiOff")
    public void disabledUiSendsNothingAndRefusesClicks(GameTestHelper helper) {
        ActionUiScenarios.disabledUiSendsNothingAndRefusesClicks(helper);
    }
}
