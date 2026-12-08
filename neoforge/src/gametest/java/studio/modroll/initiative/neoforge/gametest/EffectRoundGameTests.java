package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.EffectRoundScenarios;

/** NeoForge registration shim: delegates to the shared {@link EffectRoundScenarios} bodies. */
@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class EffectRoundGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "effectRounds", timeoutTicks = 200)
    public void effectsLandOnceARoundAtTheStartOfTheCreaturesTurn(GameTestHelper helper) {
        EffectRoundScenarios.effectsLandOnceARoundAtTheStartOfTheCreaturesTurn(helper);
    }
}
