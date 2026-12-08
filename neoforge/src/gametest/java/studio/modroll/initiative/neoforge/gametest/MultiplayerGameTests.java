package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.MultiplayerScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class MultiplayerGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "sharedRoll")
    public void everyPlayerInTheEncounterWatchesTheSameRoll(GameTestHelper helper) {
        MultiplayerScenarios.everyPlayerInTheEncounterWatchesTheSameRoll(helper);
    }

    @GameTest(template = TEMPLATE, batch = "rollAttribution")
    public void theAnimationNamesItsRoller(GameTestHelper helper) {
        MultiplayerScenarios.theAnimationNamesItsRoller(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sharedRollOff")
    public void sharedVisibilityOffKeepsTheRollAtTheExchange(GameTestHelper helper) {
        MultiplayerScenarios.sharedVisibilityOffKeepsTheRollAtTheExchange(helper);
    }

    @GameTest(template = TEMPLATE, batch = "multiplayerLateJoin")
    public void aSecondPlayerJoinsTheOrderAndGetsItsOwnUi(GameTestHelper helper) {
        MultiplayerScenarios.aSecondPlayerJoinsTheOrderAndGetsItsOwnUi(helper);
    }

    @GameTest(template = TEMPLATE, batch = "perPlayerBudget")
    public void eachPlayersUiShowsOnlyItsOwnBudget(GameTestHelper helper) {
        MultiplayerScenarios.eachPlayersUiShowsOnlyItsOwnBudget(helper);
    }

    @GameTest(template = TEMPLATE, batch = "noPvp")
    public void playersAreAlliesAndCannotFightEachOther(GameTestHelper helper) {
        MultiplayerScenarios.playersAreAlliesAndCannotFightEachOther(helper);
    }

    @GameTest(template = TEMPLATE, batch = "disconnect")
    public void aDisconnectedPlayerLeavesNothingBehind(GameTestHelper helper) {
        MultiplayerScenarios.aDisconnectedPlayerLeavesNothingBehind(helper);
    }

    @GameTest(template = TEMPLATE, batch = "timer")
    public void theTurnTimerEndsAPlayersTurnAndAdvances(GameTestHelper helper) {
        MultiplayerScenarios.theTurnTimerEndsAPlayersTurnAndAdvances(helper);
    }

    @GameTest(template = TEMPLATE, batch = "stripClock")
    public void theTurnStripCountsDownForEveryPlayer(GameTestHelper helper) {
        MultiplayerScenarios.theTurnStripCountsDownForEveryPlayer(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oneEncounterPerEntity")
    public void aHostileAlreadyFightingJoinsNoSecondEncounter(GameTestHelper helper) {
        MultiplayerScenarios.aHostileAlreadyFightingJoinsNoSecondEncounter(helper);
    }

    @GameTest(template = TEMPLATE, batch = "freedMob")
    public void aMobFreedByADisconnectJoinsAnotherPlayersEncounter(GameTestHelper helper) {
        MultiplayerScenarios.aMobFreedByADisconnectJoinsAnotherPlayersEncounter(helper);
    }

    @GameTest(template = TEMPLATE, batch = "partyPull")
    public void aNearbyPlayerRollsInWhenTheFightStarts(GameTestHelper helper) {
        MultiplayerScenarios.aNearbyPlayerRollsInWhenTheFightStarts(helper);
    }

    @GameTest(template = TEMPLATE, batch = "walkIn")
    public void aPlayerWalkingInJoinsTheRunningOrder(GameTestHelper helper) {
        MultiplayerScenarios.aPlayerWalkingInJoinsTheRunningOrder(helper);
    }

    @GameTest(template = TEMPLATE, batch = "partyPullOff")
    public void pullNearbyPlayersOffLeavesABystanderOut(GameTestHelper helper) {
        MultiplayerScenarios.pullNearbyPlayersOffLeavesABystanderOut(helper);
    }
}
