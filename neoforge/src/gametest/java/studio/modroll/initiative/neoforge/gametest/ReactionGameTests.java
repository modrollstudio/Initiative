package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.ReactionScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class ReactionGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "oaProvoke")
    public void movingOutOfReachProvokesAnOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.movingOutOfReachProvokesAnOpportunityAttack(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaTurnState")
    public void aReactionLeavesTheTurnStateUnchanged(GameTestHelper helper) {
        ReactionScenarios.aReactionLeavesTheTurnStateUnchanged(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaDisengage")
    public void disengageSuppressesTheOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.disengageSuppressesTheOpportunityAttack(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaEconomy")
    public void oneReactionPerRoundThatRefreshesAtTheReactorsTurn(GameTestHelper helper) {
        ReactionScenarios.oneReactionPerRoundThatRefreshesAtTheReactorsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaFrozen")
    public void aFrozenReactorStaysFrozenThroughItsOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.aFrozenReactorStaysFrozenThroughItsOpportunityAttack(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaIframe")
    public void opportunityAttackLandsFullDamageAfterOtherDamage(GameTestHelper helper) {
        ReactionScenarios.opportunityAttackLandsFullDamageAfterOtherDamage(helper);
    }

    @GameTest(template = TEMPLATE, batch = "oaOff")
    public void opportunityAttackOffProvokesNothing(GameTestHelper helper) {
        ReactionScenarios.opportunityAttackOffProvokesNothing(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hide")
    public void hideGrantsAdvantageOnTheNextTurnsAttackThenBreaks(GameTestHelper helper) {
        ReactionScenarios.hideGrantsAdvantageOnTheNextTurnsAttackThenBreaks(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideTie")
    public void hideTieLeavesYouSeen(GameTestHelper helper) {
        ReactionScenarios.hideTieLeavesYouSeen(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideLoss")
    public void hideLossLeavesYouSeen(GameTestHelper helper) {
        ReactionScenarios.hideLossLeavesYouSeen(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideHelp")
    public void hiddenAttackerWithHelpBreaksHiddenToo(GameTestHelper helper) {
        ReactionScenarios.hiddenAttackerWithHelpBreaksHiddenToo(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideOff")
    public void hideOffIsRejected(GameTestHelper helper) {
        ReactionScenarios.hideOffIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideDefense")
    public void attackAgainstAHiddenParticipantRollsDisadvantage(GameTestHelper helper) {
        ReactionScenarios.attackAgainstAHiddenParticipantRollsDisadvantage(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideBreakHit")
    public void hiddenBreaksWhenTheHiderIsHit(GameTestHelper helper) {
        ReactionScenarios.hiddenBreaksWhenTheHiderIsHit(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hideKeepMiss")
    public void hiddenSurvivesWhenTheHiderIsMissed(GameTestHelper helper) {
        ReactionScenarios.hiddenSurvivesWhenTheHiderIsMissed(helper);
    }

    @GameTest(template = TEMPLATE, batch = "cleanup")
    public void participantRemovalClearsEveryFlag(GameTestHelper helper) {
        ReactionScenarios.participantRemovalClearsEveryFlag(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hiddenMover")
    public void aHiddenMoverProvokesNoOpportunityAttack(GameTestHelper helper) {
        ReactionScenarios.aHiddenMoverProvokesNoOpportunityAttack(helper);
    }
}
