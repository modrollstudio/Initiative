package studio.modroll.initiative.action;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import studio.modroll.initiative.config.CoverConfig;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class BlockPlacement {

    private BlockPlacement() {}

    public static boolean allowsPlacement(ServerLevel level, Player player) {
        CoverConfig cover = InitiativeConfig.cover();
        if (!cover.blockPlacementCostsMovement() || !ActionEconomy.active()) {
            return true;
        }
        Encounter encounter =
                EncounterManager.encounterContaining(level, player.getUUID()).orElse(null);
        if (encounter == null
                || !player.getUUID().equals(encounter.turnOrder().currentTurn().orElse(null))) {
            return true;
        }
        return chargeIfAffordable(ActionEconomy.budgetOf(encounter, player), cover.blockPlacementMovementCost());
    }

    static boolean chargeIfAffordable(TurnBudget budget, double cost) {
        if (budget.movementRemaining() < cost) {
            return false;
        }
        budget.consumeMovement(cost);
        return true;
    }
}
