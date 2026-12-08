package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.HudScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class HudGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "hudStart")
    public void startBroadcastsSnapshotInInitiativeOrder(GameTestHelper helper) {
        HudScenarios.startBroadcastsSnapshotInInitiativeOrder(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudAdvance")
    public void turnAdvanceMovesCurrentActor(GameTestHelper helper) {
        HudScenarios.turnAdvanceMovesCurrentActor(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudJoin")
    public void lateJoinerAppearsInSortedSlot(GameTestHelper helper) {
        HudScenarios.lateJoinerAppearsInSortedSlot(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudRemoval")
    public void removalDropsEntryKeepingRelativeOrder(GameTestHelper helper) {
        HudScenarios.removalDropsEntryKeepingRelativeOrder(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudActingRemoval")
    public void actingParticipantRemovalPassesCurrentActor(GameTestHelper helper) {
        HudScenarios.actingParticipantRemovalPassesCurrentActor(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudEnd")
    public void encounterEndBroadcastsEmptySnapshot(GameTestHelper helper) {
        HudScenarios.encounterEndBroadcastsEmptySnapshot(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudPlayerLeave")
    public void leavingPlayerReceivesEmptySnapshot(GameTestHelper helper) {
        HudScenarios.leavingPlayerReceivesEmptySnapshot(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudNoResend")
    public void unchangedStateResendsOnlyTheClock(GameTestHelper helper) {
        HudScenarios.unchangedStateResendsOnlyTheClock(helper);
    }

    @GameTest(template = TEMPLATE, batch = "hudDisabled")
    public void disabledHudSendsNothing(GameTestHelper helper) {
        HudScenarios.disabledHudSendsNothing(helper);
    }
}
