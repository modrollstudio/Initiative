package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.AllyScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class AllyGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "allyATamedWolfBitesOnlyOnItsTurn", timeoutTicks = 400)
    public void aTamedWolfBitesOnlyOnItsTurn(GameTestHelper helper) {
        AllyScenarios.aTamedWolfBitesOnlyOnItsTurn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "allyAnAllyThatIsGoneLeavesTheFight", timeoutTicks = 400)
    public void anAllyThatIsGoneLeavesTheFight(GameTestHelper helper) {
        AllyScenarios.anAllyThatIsGoneLeavesTheFight(helper);
    }

    @GameTest(template = TEMPLATE, batch = "allyAnAllyKeepsNoFightGoing", timeoutTicks = 400)
    public void anAllyKeepsNoFightGoing(GameTestHelper helper) {
        AllyScenarios.anAllyKeepsNoFightGoing(helper);
    }

    @GameTest(template = TEMPLATE, batch = "allyACreatureAnotherModOwnsJoins", timeoutTicks = 400)
    public void aCreatureAnotherModOwnsJoins(GameTestHelper helper) {
        AllyScenarios.aCreatureAnotherModOwnsJoins(helper);
    }

    @GameTest(template = TEMPLATE, batch = "allyAHitFromAnAllyOutsideTheFightBringsItIn", timeoutTicks = 400)
    public void aHitFromAnAllyOutsideTheFightBringsItIn(GameTestHelper helper) {
        AllyScenarios.aHitFromAnAllyOutsideTheFightBringsItIn(helper);
    }

    @GameTest(template = TEMPLATE, batch = "allyWithTheToggleOffPetsStayInRealTime", timeoutTicks = 400)
    public void withTheToggleOffPetsStayInRealTime(GameTestHelper helper) {
        AllyScenarios.withTheToggleOffPetsStayInRealTime(helper);
    }
}
