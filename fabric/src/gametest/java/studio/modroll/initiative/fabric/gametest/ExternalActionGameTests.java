package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.ExternalActionScenarios;

public class ExternalActionGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "externalOutOfTurn")
    public void externalActionIsRejectedOutOfTurn(GameTestHelper helper) {
        ExternalActionScenarios.externalActionIsRejectedOutOfTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "externalSpends")
    public void externalActionRunsAndSpendsTheAction(GameTestHelper helper) {
        ExternalActionScenarios.externalActionRunsAndSpendsTheAction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "externalTarget")
    public void externalActionRejectsAFriendlyTarget(GameTestHelper helper) {
        ExternalActionScenarios.externalActionRejectsAFriendlyTarget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "externalDisabled")
    public void disabledExternalActionIsRejected(GameTestHelper helper) {
        ExternalActionScenarios.disabledExternalActionIsRejected(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "externalAnimation")
    public void externalActionRollAnimatesLikeABuiltin(GameTestHelper helper) {
        ExternalActionScenarios.externalActionRollAnimatesLikeABuiltin(helper);
    }
}
