package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.NativeActionScenarios;

public class NativeActionGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "shoveWin")
    public void shoveWinKnocksTargetBack(GameTestHelper helper) {
        NativeActionScenarios.shoveWinKnocksTargetBack(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "shoveLoss")
    public void shoveLossDoesNothingButSpendsAction(GameTestHelper helper) {
        NativeActionScenarios.shoveLossDoesNothingButSpendsAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "shoveReach")
    public void shoveOutOfReachIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOutOfReachIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "shoveTurn")
    public void shoveOutOfTurnIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOutOfTurnIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "shoveOff")
    public void shoveOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOffIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "noAction")
    public void nativeActionWithoutAnActionIsRejected(GameTestHelper helper) {
        NativeActionScenarios.nativeActionWithoutAnActionIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "blink")
    public void blinkConsumesPearlAndAction(GameTestHelper helper) {
        NativeActionScenarios.blinkConsumesPearlAndAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "blinkNoPearl")
    public void blinkWithoutPearlIsRejected(GameTestHelper helper) {
        NativeActionScenarios.blinkWithoutPearlIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "blinkOff")
    public void blinkOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.blinkOffIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "reelWin")
    public void reelWinPullsTargetTowardActor(GameTestHelper helper) {
        NativeActionScenarios.reelWinPullsTargetTowardActor(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "reelLoss")
    public void reelLossDoesNotMoveButUsesRodAndAction(GameTestHelper helper) {
        NativeActionScenarios.reelLossDoesNotMoveButUsesRodAndAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "reelNoRod")
    public void reelWithoutRodIsRejected(GameTestHelper helper) {
        NativeActionScenarios.reelWithoutRodIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "reelOff")
    public void reelOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.reelOffIsRejected(helper);
    }
}
