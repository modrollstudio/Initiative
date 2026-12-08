package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.GrappleScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class GrappleGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "grappleWin")
    public void grappleWinHoldsTheTarget(GameTestHelper helper) {
        GrappleScenarios.grappleWinHoldsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleLoss")
    public void grappleLossLeavesTheTargetFree(GameTestHelper helper) {
        GrappleScenarios.grappleLossLeavesTheTargetFree(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleHands")
    public void grappleWithBothHandsFullIsRejected(GameTestHelper helper) {
        GrappleScenarios.grappleWithBothHandsFullIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleOff")
    public void disabledGrappleIsRejected(GameTestHelper helper) {
        GrappleScenarios.disabledGrappleIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleSpeed")
    public void grappledTargetHasNoMovementOnItsTurn(GameTestHelper helper) {
        GrappleScenarios.grappledTargetHasNoMovementOnItsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "escapeOffered")
    public void escapeIsOnlyOfferedWhileGrappled(GameTestHelper helper) {
        GrappleScenarios.escapeIsOnlyOfferedWhileGrappled(helper);
    }

    @GameTest(template = TEMPLATE, batch = "escapeWin")
    public void escapeWinClearsTheHoldAndReturnsMovement(GameTestHelper helper) {
        GrappleScenarios.escapeWinClearsTheHoldAndReturnsMovement(helper);
    }

    @GameTest(template = TEMPLATE, batch = "escapeLoss")
    public void escapeLossKeepsTheHoldAndSpendsTheAction(GameTestHelper helper) {
        GrappleScenarios.escapeLossKeepsTheHoldAndSpendsTheAction(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleLeave")
    public void aGrapplerLeavingFreesItsTarget(GameTestHelper helper) {
        GrappleScenarios.aGrapplerLeavingFreesItsTarget(helper);
    }

    @GameTest(template = TEMPLATE, batch = "grappleBreak")
    public void aHoldBreaksBeyondItsDistance(GameTestHelper helper) {
        GrappleScenarios.aHoldBreaksBeyondItsDistance(helper);
    }
}
