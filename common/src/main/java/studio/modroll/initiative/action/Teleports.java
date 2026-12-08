package studio.modroll.initiative.action;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;
import studio.modroll.initiative.turn.OffTurnRestriction;

public final class Teleports {

    private static boolean movingAsInitiative;

    private Teleports() {}

    public static boolean refuses(ServerPlayer player, double x, double z) {
        if (movingAsInitiative) {
            return false;
        }
        Encounter encounter = EncounterManager.encounterContaining(player.serverLevel(), player.getUUID())
                .orElse(null);
        if (encounter == null) {
            return false;
        }
        if (OffTurnRestriction.preventsInteraction(player.serverLevel(), player)) {
            if (horizontalDistance(player.position(), x, z) == 0.0) {
                return false;
            }
            OffTurnRestriction.sendRefusal(player);
            return true;
        }
        if (!isActing(encounter, player)
                || !ActionEconomy.active()
                || !InitiativeConfig.actions().teleportsCostMovement()) {
            return false;
        }
        return refusesOnTurn(encounter, player, x, z);
    }

    public static void moveAsInitiative(Entity entity, Vec3 to) {
        movingAsInitiative = true;
        try {
            entity.teleportTo(to.x, to.y, to.z);
        } finally {
            movingAsInitiative = false;
        }
    }

    static void settle(Encounter encounter, LivingEntity entity) {
        if (entity.getUUID().equals(encounter.turnOrder().currentTurn().orElse(null))) {
            encounter.setMovementAnchor(entity.position());
        }
        OffTurnRestriction.moveAnchor(entity.getUUID(), entity.position());
    }

    private static boolean refusesOnTurn(Encounter encounter, ServerPlayer player, double x, double z) {
        TurnBudget budget = ActionEconomy.budgetOf(encounter, player);
        if (encounter.movementAnchor() == null) {
            encounter.setMovementAnchor(player.position());
        }
        if (horizontalDistance(encounter.movementAnchor(), x, z) > budget.movementRemaining()) {
            player.displayClientMessage(
                    Component.translatable("initiative.action.no_movement").withStyle(ChatFormatting.RED), true);
            return true;
        }
        encounter.noteTeleport();
        return false;
    }

    private static boolean isActing(Encounter encounter, ServerPlayer player) {
        return player.getUUID().equals(encounter.turnOrder().currentTurn().orElse(null));
    }

    private static double horizontalDistance(Vec3 from, double x, double z) {
        return Math.hypot(x - from.x, z - from.z);
    }
}
