package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.FreezeScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class FreezeGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "hold")
    public void frozenMobHoldsStillAndActsOnItsTurn(GameTestHelper helper) {
        FreezeScenarios.frozenMobHoldsStillAndActsOnItsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "exits")
    public void everyExitPathThawsFrozenState(GameTestHelper helper) {
        FreezeScenarios.everyExitPathThawsFrozenState(helper);
    }

    @GameTest(template = TEMPLATE, batch = "damage")
    public void frozenMobStillTakesDamage(GameTestHelper helper) {
        FreezeScenarios.frozenMobStillTakesDamage(helper);
    }

    @GameTest(template = TEMPLATE, batch = "exclude")
    public void excludedTypeIsNeverFrozenButKeepsItsTurnSlot(GameTestHelper helper) {
        FreezeScenarios.excludedTypeIsNeverFrozenButKeepsItsTurnSlot(helper);
    }

    @GameTest(template = TEMPLATE, batch = "effects")
    public void frozenMobStillTicksStatusEffects(GameTestHelper helper) {
        FreezeScenarios.frozenMobStillTicksStatusEffects(helper);
    }

    @GameTest(template = TEMPLATE, batch = "freezeWitchDrink", timeoutTicks = 300)
    public void aFrozenWitchDrinksNothing(GameTestHelper helper) {
        FreezeScenarios.aFrozenWitchDrinksNothing(helper);
    }

    @GameTest(template = TEMPLATE, batch = "freezeItemUse", timeoutTicks = 200)
    public void aFrozenMobFinishesNoItemUntilItsTurn(GameTestHelper helper) {
        FreezeScenarios.aFrozenMobFinishesNoItemUntilItsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "freezeCreeperFuse", timeoutTicks = 200)
    public void aFrozenCreepersFuseWaitsForItsTurn(GameTestHelper helper) {
        FreezeScenarios.aFrozenCreepersFuseWaitsForItsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "freezeToggle")
    public void freezeFlagOffThawsAndFreezesNothing(GameTestHelper helper) {
        FreezeScenarios.freezeFlagOffThawsAndFreezesNothing(helper);
    }
}
