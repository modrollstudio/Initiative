package studio.modroll.initiative.turn;

import studio.modroll.critfall.api.dice.DiceExpression;
import studio.modroll.critfall.api.dice.RollMode;
import studio.modroll.initiative.config.TurnConfig;

public final class InitiativeDerivation {

    private InitiativeDerivation() {}

    public static int bonus(double movementSpeed, TurnConfig config) {
        int raw = (int) Math.floor(movementSpeed * config.initiativeBonusPerSpeed());
        return Math.clamp(raw, 0, config.initiativeMaxBonus());
    }

    public static DiceExpression dice(boolean surprised) {
        return mode(surprised).d20Expression();
    }

    public static RollMode mode(boolean surprised) {
        return surprised ? RollMode.DISADVANTAGE : RollMode.NORMAL;
    }
}
