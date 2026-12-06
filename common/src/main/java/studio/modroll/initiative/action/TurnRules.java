package studio.modroll.initiative.action;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** What other mods change in a participant's turns, through {@code Turns.extraAction} and {@code Turns.slowed}. */
public final class TurnRules {

    private static final List<Function<LivingEntity, Set<ResourceLocation>>> EXTRA = new CopyOnWriteArrayList<>();
    private static final List<Predicate<LivingEntity>> SLOWED = new CopyOnWriteArrayList<>();

    private TurnRules() {}

    public static void onExtraAction(Function<LivingEntity, Set<ResourceLocation>> actions) {
        EXTRA.add(actions);
    }

    public static void onSlowed(Predicate<LivingEntity> slowed) {
        SLOWED.add(slowed);
    }

    /** The actions the extra action this turn allows; empty for none. */
    public static Set<ResourceLocation> extraAction(LivingEntity participant) {
        Set<ResourceLocation> actions = new HashSet<>();
        EXTRA.forEach(rule -> actions.addAll(rule.apply(participant)));
        return Set.copyOf(actions);
    }

    public static boolean slowed(LivingEntity participant) {
        return SLOWED.stream().anyMatch(rule -> rule.test(participant));
    }
}
