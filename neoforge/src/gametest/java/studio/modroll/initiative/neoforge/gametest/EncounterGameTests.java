package studio.modroll.initiative.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.gametest.EncounterScenarios;

@GameTestHolder(Initiative.MOD_ID)
@PrefixGameTestTemplate(false)
public class EncounterGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE, batch = "formation")
    public void attackFormsEncounterSuppressingBoth(GameTestHelper helper) {
        EncounterScenarios.attackFormsEncounterSuppressingBoth(helper);
    }

    @GameTest(template = TEMPLATE, batch = "exitPaths")
    public void everyExitPathClearsSuppression(GameTestHelper helper) {
        EncounterScenarios.everyExitPathClearsSuppression(helper);
    }

    @GameTest(template = TEMPLATE, batch = "outside")
    public void entityOutsideRadiusIsUntouched(GameTestHelper helper) {
        EncounterScenarios.entityOutsideRadiusIsUntouched(helper);
    }

    @GameTest(template = TEMPLATE, batch = "encounterToggle")
    public void disabledFlagFormsNoEncounter(GameTestHelper helper) {
        EncounterScenarios.disabledFlagFormsNoEncounter(helper);
    }

    @GameTest(template = TEMPLATE, batch = "whiff")
    public void whiffedAttackStillFormsEncounter(GameTestHelper helper) {
        EncounterScenarios.whiffedAttackStillFormsEncounter(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sightWall")
    public void wallKeepsAHostileOutOfTheFight(GameTestHelper helper) {
        EncounterScenarios.wallKeepsAHostileOutOfTheFight(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sightAttacker")
    public void attackerBehindAWallJoins(GameTestHelper helper) {
        EncounterScenarios.attackerBehindAWallJoins(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sightGained")
    public void gainingSightMidFightJoins(GameTestHelper helper) {
        EncounterScenarios.gainingSightMidFightJoins(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sightPlayer")
    public void playerBehindAWallJoinsOnceTheyCanSee(GameTestHelper helper) {
        EncounterScenarios.playerBehindAWallJoinsOnceTheyCanSee(helper);
    }

    @GameTest(template = TEMPLATE, batch = "neverJoins")
    public void taggedMobNeverJoins(GameTestHelper helper) {
        EncounterScenarios.taggedMobNeverJoins(helper);
    }

    @GameTest(template = TEMPLATE, batch = "posingMob")
    public void posingMobNeverJoins(GameTestHelper helper) {
        EncounterScenarios.posingMobNeverJoins(helper);
    }

    @GameTest(template = TEMPLATE, batch = "sightToggle")
    public void sightNotRequiredPullsThroughWalls(GameTestHelper helper) {
        EncounterScenarios.sightNotRequiredPullsThroughWalls(helper);
    }
}
