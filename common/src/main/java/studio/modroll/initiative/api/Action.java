package studio.modroll.initiative.api;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public interface Action {

    ResourceLocation id();

    ActionCost cost();

    ActionTargeting targeting();

    boolean enabled();

    default boolean availableTo(LivingEntity actor) {
        return true;
    }

    ActionResult perform(ActionContext context);

    default double movementCost() {
        return 0.0;
    }

    default String successKey() {
        return null;
    }

    default String failureKey() {
        return null;
    }

    default String commandLiteral() {
        return null;
    }

    default boolean listed() {
        return true;
    }

    static Builder builder(ResourceLocation id) {
        return new Builder(id);
    }

    final class Builder {

        private final ResourceLocation id;
        private Supplier<ActionCost> cost;
        private DoubleSupplier movementCost = () -> 0.0;
        private ActionTargeting targeting;
        private BooleanSupplier enabled = () -> true;
        private Predicate<LivingEntity> availableTo = actor -> true;
        private Function<ActionContext, ActionResult> effect;
        private String successKey;
        private String failureKey;
        private String commandLiteral;
        private boolean listed = true;

        private Builder(ResourceLocation id) {
            this.id = id;
        }

        public Builder cost(ActionCost cost) {
            return cost(() -> cost);
        }

        public Builder cost(Supplier<ActionCost> cost) {
            this.cost = cost;
            return this;
        }

        public Builder cost(ActionCost cost, DoubleSupplier movementCost) {
            this.movementCost = movementCost;
            return cost(() -> cost);
        }

        public Builder targeting(ActionTargeting targeting) {
            this.targeting = targeting;
            return this;
        }

        public Builder enabled(BooleanSupplier enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder messages(String successKey, String failureKey) {
            this.successKey = successKey;
            this.failureKey = failureKey;
            return this;
        }

        public Builder commandLiteral(String commandLiteral) {
            this.commandLiteral = commandLiteral;
            return this;
        }

        public Builder listed(boolean listed) {
            this.listed = listed;
            return this;
        }

        public Builder availableTo(Predicate<LivingEntity> availableTo) {
            this.availableTo = availableTo;
            return this;
        }

        public Builder effect(Function<ActionContext, ActionResult> effect) {
            this.effect = effect;
            return this;
        }

        public Action build() {
            if (cost == null || targeting == null || effect == null) {
                throw new IllegalStateException("action " + id + " needs a cost, targeting and an effect");
            }
            return new BuiltAction(
                    id,
                    cost,
                    movementCost,
                    targeting,
                    enabled,
                    availableTo,
                    effect,
                    successKey,
                    failureKey,
                    commandLiteral,
                    listed);
        }
    }
}
