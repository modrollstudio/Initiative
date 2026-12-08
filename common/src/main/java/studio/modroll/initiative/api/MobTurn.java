package studio.modroll.initiative.api;

import net.minecraft.world.entity.Mob;

@FunctionalInterface
public interface MobTurn {

    boolean tick(Mob mob, Turn turn);

    record Turn(int ticks, double movementLeft) {}
}
