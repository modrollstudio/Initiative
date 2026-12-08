package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.TurnOrderScenarios;

public class TurnOrderGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "order")
    public void forcedRollsProduceExactTurnOrder(GameTestHelper helper) {
        TurnOrderScenarios.forcedRollsProduceExactTurnOrder(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rounds")
    public void endTurnWalksOrderAndRounds(GameTestHelper helper) {
        TurnOrderScenarios.endTurnWalksOrderAndRounds(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "timeout")
    public void turnTimeoutAdvancesWithoutEndTurn(GameTestHelper helper) {
        TurnOrderScenarios.turnTimeoutAdvancesWithoutEndTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "turnOrderLateJoin")
    public void lateJoinerInsertsWithoutStealingTheTurn(GameTestHelper helper) {
        TurnOrderScenarios.lateJoinerInsertsWithoutStealingTheTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "removal")
    public void removalUpdatesOrderAndCurrentTurn(GameTestHelper helper) {
        TurnOrderScenarios.removalUpdatesOrderAndCurrentTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "tieBreak")
    public void equalRollsBreakTiesByJoinOrder(GameTestHelper helper) {
        TurnOrderScenarios.equalRollsBreakTiesByJoinOrder(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "mobTimeout")
    public void aMobsTurnTimesOutFasterThanAPlayers(GameTestHelper helper) {
        TurnOrderScenarios.aMobsTurnTimesOutFasterThanAPlayers(helper);
    }
}
