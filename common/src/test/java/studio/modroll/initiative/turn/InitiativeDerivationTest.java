package studio.modroll.initiative.turn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import studio.modroll.critfall.api.dice.DiceExpression;
import studio.modroll.initiative.config.TestConfigs;
import studio.modroll.initiative.config.TurnConfig;

class InitiativeDerivationTest {

    private static final TurnConfig CONFIG = TestConfigs.turns()
            .with("turn_timeout_ticks", 100)
            .with("mob_turn_timeout_ticks", 100)
            .with("restrict_players_off_turn", false)
            .build();

    @Test
    void scalesMovementSpeedAndFloors() {
        assertEquals(2, InitiativeDerivation.bonus(0.1, CONFIG));
        assertEquals(4, InitiativeDerivation.bonus(0.23, CONFIG));
        assertEquals(6, InitiativeDerivation.bonus(0.3, CONFIG));
    }

    @Test
    void clampsToConfiguredMaximum() {
        assertEquals(12, InitiativeDerivation.bonus(5.0, CONFIG));
    }

    @Test
    void neverGoesBelowZero() {
        assertEquals(0, InitiativeDerivation.bonus(-1.0, CONFIG));
        assertEquals(0, InitiativeDerivation.bonus(0.0, CONFIG));
    }

    @Test
    void aSurprisedJoinerKeepsTheLowerOfTwoD20s() {
        assertEquals(DiceExpression.parse("2d20kl1"), InitiativeDerivation.dice(true));
        assertEquals(DiceExpression.parse("1d20"), InitiativeDerivation.dice(false));
    }
}
