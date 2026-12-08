package studio.modroll.initiative.turn;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.action.Launches;
import studio.modroll.initiative.action.RangedAttacks;
import studio.modroll.initiative.action.Teleports;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TurnConfig;
import studio.modroll.initiative.encounter.Encounter;
import studio.modroll.initiative.encounter.EncounterManager;

public final class OffTurnRestriction {

    public static final float UNCHANGED_FIELD_OF_VIEW = 1.0f;
    public static final ResourceLocation ROOT_ID =
            ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "off_turn_root");
    private static final double REMOVE_ALL_SPEED = -1.0;
    private static final AttributeModifier ROOT =
            new AttributeModifier(ROOT_ID, REMOVE_ALL_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private static final Map<UUID, Vec3> ANCHORS = new ConcurrentHashMap<>();

    private OffTurnRestriction() {}

    public static void sendRefusal(Player player) {
        player.displayClientMessage(
                Component.translatable("initiative.action.not_your_turn").withStyle(ChatFormatting.RED), true);
    }

    public static boolean preventsItemUse(ServerLevel level, Player player, ItemStack stack) {
        return !loadsACrossbow(stack) && preventsInteraction(level, player);
    }

    public static void refuseItemUse(Player player) {
        sendRefusal(player);
        player.inventoryMenu.sendAllDataToRemote();
    }

    public static boolean preventsInteraction(ServerLevel level, Player player) {
        Encounter encounter =
                EncounterManager.encounterContaining(level, player.getUUID()).orElse(null);
        if (encounter == null) {
            return false;
        }
        return holds(InitiativeConfig.turns(), encounter.turnOrder().isActing(player.getUUID()));
    }

    public static void reconcile(ServerLevel level, Encounter encounter, TurnConfig turns) {
        for (UUID participant : encounter.participants()) {
            if (level.getEntity(participant) instanceof Player player
                    && holds(turns, encounter.turnOrder().isActing(participant))) {
                hold(player);
            } else {
                release(level, participant);
            }
        }
    }

    public static void release(ServerLevel level, UUID participant) {
        if (ANCHORS.remove(participant) == null) {
            return;
        }
        LivingEntity held = heldEntity(level, participant);
        if (held != null) {
            unroot(held);
        }
    }

    public static void clear() {
        ANCHORS.clear();
    }

    public static void moveAnchor(UUID participant, Vec3 to) {
        ANCHORS.computeIfPresent(participant, (id, anchor) -> to);
    }

    public static boolean isHeld(UUID participant) {
        return ANCHORS.containsKey(participant);
    }

    public static boolean isRooted(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(ROOT_ID);
    }

    static boolean holds(TurnConfig turns, boolean acting) {
        return turns.enabled() && turns.restrictPlayersOffTurn() && !acting;
    }

    static Vec3 heldPosition(Vec3 anchor, Vec3 current, boolean inFluid) {
        return new Vec3(anchor.x, inFluid ? anchor.y : current.y, anchor.z);
    }

    private static void hold(Player player) {
        UUID id = player.getUUID();
        Vec3 current = player.position();
        root(player);
        RangedAttacks.lowerDrawnWeapon(player);
        if (Launches.inFlight(player)) {
            ANCHORS.put(id, current);
            return;
        }
        Vec3 anchor = ANCHORS.computeIfAbsent(id, key -> current);
        Vec3 held = heldPosition(anchor, current, standsInFluid(player));
        ANCHORS.replace(id, held);
        if (!held.equals(current)) {
            Teleports.moveAsInitiative(player, held);
        }
    }

    private static boolean standsInFluid(Player player) {
        return !player.level().getFluidState(player.blockPosition()).isEmpty();
    }

    private static LivingEntity heldEntity(ServerLevel level, UUID participant) {
        if (level.getEntity(participant) instanceof LivingEntity entity) {
            return entity;
        }
        return level.getServer().getPlayerList().getPlayer(participant);
    }

    private static void root(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !isRooted(entity)) {
            speed.addTransientModifier(ROOT);
        }
    }

    private static void unroot(LivingEntity entity) {
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ROOT_ID);
        }
    }

    private static boolean loadsACrossbow(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && !CrossbowItem.isCharged(stack);
    }
}
