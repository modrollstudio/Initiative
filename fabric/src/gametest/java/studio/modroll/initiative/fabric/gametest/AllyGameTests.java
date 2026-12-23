package studio.modroll.initiative.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.initiative.gametest.AllyScenarios;

public class AllyGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "allyATamedWolfBitesOnlyOnItsTurn", timeoutTicks = 400)
    public void aTamedWolfBitesOnlyOnItsTurn(GameTestHelper helper) {
        AllyScenarios.aTamedWolfBitesOnlyOnItsTurn(helper);
    }

    @GameTest(
            template = FabricGameTest.EMPTY_STRUCTURE,
            batch = "allyAnAllyThatIsGoneLeavesTheFight",
            timeoutTicks = 400)
    public void anAllyThatIsGoneLeavesTheFight(GameTestHelper helper) {
        AllyScenarios.anAllyThatIsGoneLeavesTheFight(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "allyAnAllyKeepsNoFightGoing", timeoutTicks = 400)
    public void anAllyKeepsNoFightGoing(GameTestHelper helper) {
        AllyScenarios.anAllyKeepsNoFightGoing(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "allyACreatureAnotherModOwnsJoins", timeoutTicks = 400)
    public void aCreatureAnotherModOwnsJoins(GameTestHelper helper) {
        AllyScenarios.aCreatureAnotherModOwnsJoins(helper);
    }

    @GameTest(
            template = FabricGameTest.EMPTY_STRUCTURE,
            batch = "allyAHitFromAnAllyOutsideTheFightBringsItIn",
            timeoutTicks = 400)
    public void aHitFromAnAllyOutsideTheFightBringsItIn(GameTestHelper helper) {
        AllyScenarios.aHitFromAnAllyOutsideTheFightBringsItIn(helper);
    }

    @GameTest(
            template = FabricGameTest.EMPTY_STRUCTURE,
            batch = "allyWithTheToggleOffPetsStayInRealTime",
            timeoutTicks = 400)
    public void withTheToggleOffPetsStayInRealTime(GameTestHelper helper) {
        AllyScenarios.withTheToggleOffPetsStayInRealTime(helper);
    }
}
