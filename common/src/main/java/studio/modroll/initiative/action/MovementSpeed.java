package studio.modroll.initiative.action;

import java.util.Collection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import studio.modroll.initiative.config.ActionConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.turn.OffTurnRestriction;

public final class MovementSpeed {

    private static final ResourceLocation SPRINTING = ResourceLocation.withDefaultNamespace("sprinting");

    private MovementSpeed() {}

    public static double fullBudget(LivingEntity entity) {
        ActionConfig actions = InitiativeConfig.actions();
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!actions.movementScalesWithSpeed() || speed == null) {
            return actions.movementBudgetBlocks();
        }
        return actions.movementBudgetBlocks() * factor(speed.getBaseValue(), speed.getModifiers());
    }

    static double factor(double walkingSpeed, Collection<AttributeModifier> modifiers) {
        if (walkingSpeed <= 0.0) {
            return 1.0;
        }
        double added = walkingSpeed + sum(modifiers, AttributeModifier.Operation.ADD_VALUE);
        double speed = added * (1.0 + sum(modifiers, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        for (AttributeModifier modifier : modifiers) {
            if (counts(modifier, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)) {
                speed *= 1.0 + modifier.amount();
            }
        }
        return Math.max(0.0, speed) / walkingSpeed;
    }

    private static double sum(Collection<AttributeModifier> modifiers, AttributeModifier.Operation operation) {
        return modifiers.stream()
                .filter(modifier -> counts(modifier, operation))
                .mapToDouble(AttributeModifier::amount)
                .sum();
    }

    private static boolean counts(AttributeModifier modifier, AttributeModifier.Operation operation) {
        return modifier.operation() == operation
                && !modifier.id().equals(OffTurnRestriction.ROOT_ID)
                && !modifier.id().equals(SPRINTING);
    }
}
