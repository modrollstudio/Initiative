package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.SpellSupportScenarios;

/** Fabric registration shim: delegates to the shared {@link SpellSupportScenarios} bodies. */
public class SpellSupportGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_anUnlistedActionChecksAndStepsForFree")
    public void anUnlistedActionChecksAndStepsForFree(GameTestHelper helper) {
        SpellSupportScenarios.anUnlistedActionChecksAndStepsForFree(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_turnListenersFollowTheTurns")
    public void turnListenersFollowTheTurns(GameTestHelper helper) {
        SpellSupportScenarios.turnListenersFollowTheTurns(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_engageStartsAFight")
    public void engageStartsAFight(GameTestHelper helper) {
        SpellSupportScenarios.engageStartsAFight(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_spendReactionTakesItsReaction")
    public void spendReactionTakesItsReaction(GameTestHelper helper) {
        SpellSupportScenarios.spendReactionTakesItsReaction(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_aPreparedAttackCarriesTheFightsRules")
    public void aPreparedAttackCarriesTheFightsRules(GameTestHelper helper) {
        SpellSupportScenarios.aPreparedAttackCarriesTheFightsRules(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_anIncapacitatedCreaturePassesItsTurn")
    public void anIncapacitatedCreaturePassesItsTurn(GameTestHelper helper) {
        SpellSupportScenarios.anIncapacitatedCreaturePassesItsTurn(helper);
    }

    @GameTest(
            template = FabricGameTest.EMPTY_STRUCTURE,
            batch = "spellSupport_anImmobilizedCreatureHasNoMovementOrDodge")
    public void anImmobilizedCreatureHasNoMovementOrDodge(GameTestHelper helper) {
        SpellSupportScenarios.anImmobilizedCreatureHasNoMovementOrDodge(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_anExtraActionTakesOnlyItsActions")
    public void anExtraActionTakesOnlyItsActions(GameTestHelper helper) {
        SpellSupportScenarios.anExtraActionTakesOnlyItsActions(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "spellSupport_aSlowedTurnTakesAnActionOrABonusAction")
    public void aSlowedTurnTakesAnActionOrABonusAction(GameTestHelper helper) {
        SpellSupportScenarios.aSlowedTurnTakesAnActionOrABonusAction(helper);
    }
}
