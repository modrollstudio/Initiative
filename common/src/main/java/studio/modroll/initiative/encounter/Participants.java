package studio.modroll.initiative.encounter;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

public final class Participants {

    private Participants() {}

    public static Optional<Player> playerAnywhere(ServerLevel level, UUID participant) {
        Player online = level.getServer().getPlayerList().getPlayer(participant);
        if (online != null) {
            return Optional.of(online);
        }
        return level.getEntity(participant) instanceof Player player ? Optional.of(player) : Optional.empty();
    }
}
