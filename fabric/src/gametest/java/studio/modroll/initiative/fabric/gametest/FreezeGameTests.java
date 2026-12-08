package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.FreezeScenarios;

public class FreezeGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "hold")
    public void frozenMobHoldsStillAndActsOnItsTurn(GameTestHelper helper) {
        FreezeScenarios.frozenMobHoldsStillAndActsOnItsTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "exits")
    public void everyExitPathThawsFrozenState(GameTestHelper helper) {
        FreezeScenarios.everyExitPathThawsFrozenState(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "damage")
    public void frozenMobStillTakesDamage(GameTestHelper helper) {
        FreezeScenarios.frozenMobStillTakesDamage(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "exclude")
    public void excludedTypeIsNeverFrozenButKeepsItsTurnSlot(GameTestHelper helper) {
        FreezeScenarios.excludedTypeIsNeverFrozenButKeepsItsTurnSlot(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "effects")
    public void frozenMobStillTicksStatusEffects(GameTestHelper helper) {
        FreezeScenarios.frozenMobStillTicksStatusEffects(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "freezeWitchDrink", timeoutTicks = 300)
    public void aFrozenWitchDrinksNothing(GameTestHelper helper) {
        FreezeScenarios.aFrozenWitchDrinksNothing(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "freezeItemUse", timeoutTicks = 200)
    public void aFrozenMobFinishesNoItemUntilItsTurn(GameTestHelper helper) {
        FreezeScenarios.aFrozenMobFinishesNoItemUntilItsTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "freezeCreeperFuse", timeoutTicks = 200)
    public void aFrozenCreepersFuseWaitsForItsTurn(GameTestHelper helper) {
        FreezeScenarios.aFrozenCreepersFuseWaitsForItsTurn(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "freezeToggle")
    public void freezeFlagOffThawsAndFreezesNothing(GameTestHelper helper) {
        FreezeScenarios.freezeFlagOffThawsAndFreezesNothing(helper);
    }
}
