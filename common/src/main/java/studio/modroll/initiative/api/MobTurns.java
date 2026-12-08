package studio.modroll.initiative.api;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.action.Concealment;
import studio.modroll.initiative.action.CustomMobTurns;
import studio.modroll.initiative.encounter.EncounterManager;

public final class MobTurns {

    private MobTurns() {}

    public static void register(Predicate<Mob> handles, MobTurn turn) {
        CustomMobTurns.register(handles, turn);
    }

    public static boolean enabled() {
        return CustomMobTurns.enabled();
    }

    public static void joinsHidden(Predicate<Mob> hides) {
        CustomMobTurns.addJoinsHidden(hides);
    }

    public static boolean ambush(Mob mob, Player target) {
        return EncounterManager.ambush(mob, target);
    }

    public static boolean hidden(LivingEntity creature) {
        return Concealment.hidden(creature);
    }
}
