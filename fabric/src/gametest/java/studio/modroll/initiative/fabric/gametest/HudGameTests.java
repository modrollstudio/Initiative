package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.HudScenarios;

public class HudGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudStart")
    public void startBroadcastsSnapshotInInitiativeOrder(GameTestHelper helper) {
        HudScenarios.startBroadcastsSnapshotInInitiativeOrder(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudAdvance")
    public void turnAdvanceMovesCurrentActor(GameTestHelper helper) {
        HudScenarios.turnAdvanceMovesCurrentActor(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudJoin")
    public void lateJoinerAppearsInSortedSlot(GameTestHelper helper) {
        HudScenarios.lateJoinerAppearsInSortedSlot(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudRemoval")
    public void removalDropsEntryKeepingRelativeOrder(GameTestHelper helper) {
        HudScenarios.removalDropsEntryKeepingRelativeOrder(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudActingRemoval")
    public void actingParticipantRemovalPassesCurrentActor(GameTestHelper helper) {
        HudScenarios.actingParticipantRemovalPassesCurrentActor(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudEnd")
    public void encounterEndBroadcastsEmptySnapshot(GameTestHelper helper) {
        HudScenarios.encounterEndBroadcastsEmptySnapshot(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudPlayerLeave")
    public void leavingPlayerReceivesEmptySnapshot(GameTestHelper helper) {
        HudScenarios.leavingPlayerReceivesEmptySnapshot(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudNoResend")
    public void unchangedStateResendsOnlyTheClock(GameTestHelper helper) {
        HudScenarios.unchangedStateResendsOnlyTheClock(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hudDisabled")
    public void disabledHudSendsNothing(GameTestHelper helper) {
        HudScenarios.disabledHudSendsNothing(helper);
    }
}
