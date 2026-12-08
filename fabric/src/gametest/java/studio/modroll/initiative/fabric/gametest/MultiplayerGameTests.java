package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.MultiplayerScenarios;

public class MultiplayerGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "sharedRoll")
    public void everyPlayerInTheEncounterWatchesTheSameRoll(GameTestHelper helper) {
        MultiplayerScenarios.everyPlayerInTheEncounterWatchesTheSameRoll(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "rollAttribution")
    public void theAnimationNamesItsRoller(GameTestHelper helper) {
        MultiplayerScenarios.theAnimationNamesItsRoller(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "sharedRollOff")
    public void sharedVisibilityOffKeepsTheRollAtTheExchange(GameTestHelper helper) {
        MultiplayerScenarios.sharedVisibilityOffKeepsTheRollAtTheExchange(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "multiplayerLateJoin")
    public void aSecondPlayerJoinsTheOrderAndGetsItsOwnUi(GameTestHelper helper) {
        MultiplayerScenarios.aSecondPlayerJoinsTheOrderAndGetsItsOwnUi(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "perPlayerBudget")
    public void eachPlayersUiShowsOnlyItsOwnBudget(GameTestHelper helper) {
        MultiplayerScenarios.eachPlayersUiShowsOnlyItsOwnBudget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "noPvp")
    public void playersAreAlliesAndCannotFightEachOther(GameTestHelper helper) {
        MultiplayerScenarios.playersAreAlliesAndCannotFightEachOther(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "disconnect")
    public void aDisconnectedPlayerLeavesNothingBehind(GameTestHelper helper) {
        MultiplayerScenarios.aDisconnectedPlayerLeavesNothingBehind(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "timer")
    public void theTurnTimerEndsAPlayersTurnAndAdvances(GameTestHelper helper) {
        MultiplayerScenarios.theTurnTimerEndsAPlayersTurnAndAdvances(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "stripClock")
    public void theTurnStripCountsDownForEveryPlayer(GameTestHelper helper) {
        MultiplayerScenarios.theTurnStripCountsDownForEveryPlayer(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oneEncounterPerEntity")
    public void aHostileAlreadyFightingJoinsNoSecondEncounter(GameTestHelper helper) {
        MultiplayerScenarios.aHostileAlreadyFightingJoinsNoSecondEncounter(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "freedMob")
    public void aMobFreedByADisconnectJoinsAnotherPlayersEncounter(GameTestHelper helper) {
        MultiplayerScenarios.aMobFreedByADisconnectJoinsAnotherPlayersEncounter(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "partyPull")
    public void aNearbyPlayerRollsInWhenTheFightStarts(GameTestHelper helper) {
        MultiplayerScenarios.aNearbyPlayerRollsInWhenTheFightStarts(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "walkIn")
    public void aPlayerWalkingInJoinsTheRunningOrder(GameTestHelper helper) {
        MultiplayerScenarios.aPlayerWalkingInJoinsTheRunningOrder(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "partyPullOff")
    public void pullNearbyPlayersOffLeavesABystanderOut(GameTestHelper helper) {
        MultiplayerScenarios.pullNearbyPlayersOffLeavesABystanderOut(helper);
    }
}
