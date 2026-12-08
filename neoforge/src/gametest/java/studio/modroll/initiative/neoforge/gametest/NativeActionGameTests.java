package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.NativeActionScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class NativeActionGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "shoveWin")
    public void shoveWinKnocksTargetBack(GameTestHelper helper) {
        NativeActionScenarios.shoveWinKnocksTargetBack(helper);
    }

    @GameTest(template = TEMPLATE, batch = "shoveLoss")
    public void shoveLossDoesNothingButSpendsAction(GameTestHelper helper) {
        NativeActionScenarios.shoveLossDoesNothingButSpendsAction(helper);
    }

    @GameTest(template = TEMPLATE, batch = "shoveReach")
    public void shoveOutOfReachIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOutOfReachIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "shoveTurn")
    public void shoveOutOfTurnIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOutOfTurnIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "shoveOff")
    public void shoveOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.shoveOffIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "noAction")
    public void nativeActionWithoutAnActionIsRejected(GameTestHelper helper) {
        NativeActionScenarios.nativeActionWithoutAnActionIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "blink")
    public void blinkConsumesPearlAndAction(GameTestHelper helper) {
        NativeActionScenarios.blinkConsumesPearlAndAction(helper);
    }

    @GameTest(template = TEMPLATE, batch = "blinkNoPearl")
    public void blinkWithoutPearlIsRejected(GameTestHelper helper) {
        NativeActionScenarios.blinkWithoutPearlIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "blinkOff")
    public void blinkOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.blinkOffIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "reelWin")
    public void reelWinPullsTargetTowardActor(GameTestHelper helper) {
        NativeActionScenarios.reelWinPullsTargetTowardActor(helper);
    }

    @GameTest(template = TEMPLATE, batch = "reelLoss")
    public void reelLossDoesNotMoveButUsesRodAndAction(GameTestHelper helper) {
        NativeActionScenarios.reelLossDoesNotMoveButUsesRodAndAction(helper);
    }

    @GameTest(template = TEMPLATE, batch = "reelNoRod")
    public void reelWithoutRodIsRejected(GameTestHelper helper) {
        NativeActionScenarios.reelWithoutRodIsRejected(helper);
    }

    @GameTest(template = TEMPLATE, batch = "reelOff")
    public void reelOffIsRejected(GameTestHelper helper) {
        NativeActionScenarios.reelOffIsRejected(helper);
    }
}
