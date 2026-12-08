package studio.modroll.initiative.action;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;

public record RangedShot(UUID shooter, Vec3 origin, Vec3 eye, boolean advantage, boolean inMelee, long firedAt) {}
