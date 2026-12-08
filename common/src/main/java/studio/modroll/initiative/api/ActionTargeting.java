package studio.modroll.initiative.api;

import java.util.function.DoubleSupplier;

public sealed interface ActionTargeting {

    enum Side {
        ENEMY,
        ALLY,
        ANY
    }

    record None() implements ActionTargeting {}

    record Self() implements ActionTargeting {}

    record Position() implements ActionTargeting {}

    record Entity(Side side, DoubleSupplier reachBlocks) implements ActionTargeting {}

    static ActionTargeting none() {
        return new None();
    }

    static ActionTargeting self() {
        return new Self();
    }

    static ActionTargeting position() {
        return new Position();
    }

    static ActionTargeting entity(Side side) {
        return new Entity(side, () -> Double.NaN);
    }

    static ActionTargeting entity(Side side, DoubleSupplier reachBlocks) {
        return new Entity(side, reachBlocks);
    }
}
