package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.TurnOrderScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class TurnOrderGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "order")
    public void forcedRollsProduceExactTurnOrder(GameTestHelper helper) {
        TurnOrderScenarios.forcedRollsProduceExactTurnOrder(helper);
    }

    @GameTest(template = TEMPLATE, batch = "rounds")
    public void endTurnWalksOrderAndRounds(GameTestHelper helper) {
        TurnOrderScenarios.endTurnWalksOrderAndRounds(helper);
    }

    @GameTest(template = TEMPLATE, batch = "timeout")
    public void turnTimeoutAdvancesWithoutEndTurn(GameTestHelper helper) {
        TurnOrderScenarios.turnTimeoutAdvancesWithoutEndTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "turnOrderLateJoin")
    public void lateJoinerInsertsWithoutStealingTheTurn(GameTestHelper helper) {
        TurnOrderScenarios.lateJoinerInsertsWithoutStealingTheTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "removal")
    public void removalUpdatesOrderAndCurrentTurn(GameTestHelper helper) {
        TurnOrderScenarios.removalUpdatesOrderAndCurrentTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "tieBreak")
    public void equalRollsBreakTiesByJoinOrder(GameTestHelper helper) {
        TurnOrderScenarios.equalRollsBreakTiesByJoinOrder(helper);
    }

    @GameTest(template = TEMPLATE, batch = "mobTimeout")
    public void aMobsTurnTimesOutFasterThanAPlayers(GameTestHelper helper) {
        TurnOrderScenarios.aMobsTurnTimesOutFasterThanAPlayers(helper);
    }
}
