package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.GrappleScenarios;

public class GrappleGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleWin")
    public void grappleWinHoldsTheTarget(GameTestHelper helper) {
        GrappleScenarios.grappleWinHoldsTheTarget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleLoss")
    public void grappleLossLeavesTheTargetFree(GameTestHelper helper) {
        GrappleScenarios.grappleLossLeavesTheTargetFree(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleHands")
    public void grappleWithBothHandsFullIsRejected(GameTestHelper helper) {
        GrappleScenarios.grappleWithBothHandsFullIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleOff")
    public void disabledGrappleIsRejected(GameTestHelper helper) {
        GrappleScenarios.disabledGrappleIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleSpeed")
    public void grappledTargetHasNoMovementOnItsTurn(GameTestHelper helper) {
        GrappleScenarios.grappledTargetHasNoMovementOnItsTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "escapeOffered")
    public void escapeIsOnlyOfferedWhileGrappled(GameTestHelper helper) {
        GrappleScenarios.escapeIsOnlyOfferedWhileGrappled(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "escapeWin")
    public void escapeWinClearsTheHoldAndReturnsMovement(GameTestHelper helper) {
        GrappleScenarios.escapeWinClearsTheHoldAndReturnsMovement(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "escapeLoss")
    public void escapeLossKeepsTheHoldAndSpendsTheAction(GameTestHelper helper) {
        GrappleScenarios.escapeLossKeepsTheHoldAndSpendsTheAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleLeave")
    public void aGrapplerLeavingFreesItsTarget(GameTestHelper helper) {
        GrappleScenarios.aGrapplerLeavingFreesItsTarget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "grappleBreak")
    public void aHoldBreaksBeyondItsDistance(GameTestHelper helper) {
        GrappleScenarios.aHoldBreaksBeyondItsDistance(helper);
    }
}
