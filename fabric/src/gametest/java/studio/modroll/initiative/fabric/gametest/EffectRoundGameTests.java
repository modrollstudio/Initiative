package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.EffectRoundScenarios;

/** Fabric registration shim: delegates to the shared {@link EffectRoundScenarios} bodies. */
public class EffectRoundGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "effectRounds", timeoutTicks = 200)
    public void effectsLandOnceARoundAtTheStartOfTheCreaturesTurn(GameTestHelper helper) {
        EffectRoundScenarios.effectsLandOnceARoundAtTheStartOfTheCreaturesTurn(helper);
    }
}
