package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.ReactionScenarios;

public class ReactionGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaProvoke")
    public void movingOutOfReachProvokesAnOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.movingOutOfReachProvokesAnOpportunityAttack(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaTurnState")
    public void aReactionLeavesTheTurnStateUnchanged(GameTestHelper helper) {
        ReactionScenarios.aReactionLeavesTheTurnStateUnchanged(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaDisengage")
    public void disengageSuppressesTheOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.disengageSuppressesTheOpportunityAttack(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaEconomy")
    public void oneReactionPerRoundThatRefreshesAtTheReactorsTurn(GameTestHelper helper) {
        ReactionScenarios.oneReactionPerRoundThatRefreshesAtTheReactorsTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaFrozen")
    public void aFrozenReactorStaysFrozenThroughItsOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.aFrozenReactorStaysFrozenThroughItsOpportunityAttack(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaIframe")
    public void opportunityAttackLandsFullDamageAfterOtherDamage(GameTestHelper helper) {
        ReactionScenarios.opportunityAttackLandsFullDamageAfterOtherDamage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "oaOff")
    public void opportunityAttackOffProvokesNothing(GameTestHelper helper) {
        ReactionScenarios.opportunityAttackOffProvokesNothing(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hide")
    public void hideGrantsAdvantageOnTheNextTurnsAttackThenBreaks(GameTestHelper helper) {
        ReactionScenarios.hideGrantsAdvantageOnTheNextTurnsAttackThenBreaks(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideTie")
    public void hideTieLeavesYouSeen(GameTestHelper helper) {
        ReactionScenarios.hideTieLeavesYouSeen(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideLoss")
    public void hideLossLeavesYouSeen(GameTestHelper helper) {
        ReactionScenarios.hideLossLeavesYouSeen(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideHelp")
    public void hiddenAttackerWithHelpBreaksHiddenToo(GameTestHelper helper) {
        ReactionScenarios.hiddenAttackerWithHelpBreaksHiddenToo(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideOff")
    public void hideOffIsRejected(GameTestHelper helper) {
        ReactionScenarios.hideOffIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideDefense")
    public void attackAgainstAHiddenParticipantRollsDisadvantage(GameTestHelper helper) {
        ReactionScenarios.attackAgainstAHiddenParticipantRollsDisadvantage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideBreakHit")
    public void hiddenBreaksWhenTheHiderIsHit(GameTestHelper helper) {
        ReactionScenarios.hiddenBreaksWhenTheHiderIsHit(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hideKeepMiss")
    public void hiddenSurvivesWhenTheHiderIsMissed(GameTestHelper helper) {
        ReactionScenarios.hiddenSurvivesWhenTheHiderIsMissed(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "cleanup")
    public void participantRemovalClearsEveryFlag(GameTestHelper helper) {
        ReactionScenarios.participantRemovalClearsEveryFlag(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hiddenMover")
    public void aHiddenMoverProvokesNoOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.aHiddenMoverProvokesNoOpportunityAttack(helper);
    }
}
