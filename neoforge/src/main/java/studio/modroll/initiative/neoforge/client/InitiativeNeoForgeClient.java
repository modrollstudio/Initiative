package studio.modroll.initiative.neoforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import studio.modroll.initiative.Initiative;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.hud.TurnOrderClientCache;
import studio.modroll.initiative.hud.client.TurnOrderHudRenderer;
import studio.modroll.initiative.neoforge.mixin.BossHealthOverlayAccessor;
import studio.modroll.initiative.neoforge.mixin.GuiAccessor;
import studio.modroll.initiative.roll.client.RollHud;
import studio.modroll.initiative.turn.OffTurnRestriction;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.client.ActionBarRenderer;
import studio.modroll.initiative.ui.client.ActionUiInput;

@Mod(value = Initiative.MOD_ID, dist = Dist.CLIENT)
public final class InitiativeNeoForgeClient {

    private static final KeyMapping ACTION_PANEL = new KeyMapping(
            "key.initiative.action_panel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.initiative");

    private static final KeyMapping END_TURN = new KeyMapping(
            "key.initiative.end_turn",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_ENTER,
            "key.categories.initiative");

    public InitiativeNeoForgeClient(IEventBus modBus) {
        ActionUiInput.setSender(PacketDistributor::sendToServer);
        VanillaHud.setAccess(new LoaderVanillaHud());
        modBus.addListener(InitiativeNeoForgeClient::onRegisterGuiLayers);
        modBus.addListener(InitiativeNeoForgeClient::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(InitiativeNeoForgeClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(InitiativeNeoForgeClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(InitiativeNeoForgeClient::onComputeFovModifier);
    }

    private static void onComputeFovModifier(ComputeFovModifierEvent event) {
        if (OffTurnRestriction.isRooted(event.getPlayer())) {
            event.setNewFovModifier(OffTurnRestriction.UNCHANGED_FIELD_OF_VIEW);
        }
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "turn_order"),
                (graphics, deltaTracker) -> TurnOrderClientCache.current()
                        .ifPresent(snapshot -> TurnOrderHudRenderer.render(graphics, snapshot)));
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "action_bar"),
                (graphics, deltaTracker) -> ActionBarRenderer.renderHud(graphics));
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(Initiative.MOD_ID, "roll_animation"),
                (graphics, deltaTracker) -> RollHud.render(graphics));
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ACTION_PANEL);
        event.register(END_TURN);
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        ActionUiInput.tick(Minecraft.getInstance());
        while (ACTION_PANEL.consumeClick()) {
            ActionUiInput.openPanel();
        }
        while (END_TURN.consumeClick()) {
            ActionUiInput.endTurn();
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        TurnOrderClientCache.clear();
        ActionUiClientCache.clear();
        ActionUiInput.cancel();
        RollHud.clear();
    }

    private static final class LoaderVanillaHud implements VanillaHud.Access {

        @Override
        public int bossBars() {
            return ((BossHealthOverlayAccessor) Minecraft.getInstance().gui.getBossOverlay())
                    .initiative$events()
                    .size();
        }

        @Override
        public Optional<Component> overlayMessage() {
            GuiAccessor gui = (GuiAccessor) Minecraft.getInstance().gui;
            return gui.initiative$overlayMessageTime() > 0
                    ? Optional.ofNullable(gui.initiative$overlayMessage())
                    : Optional.empty();
        }

        @Override
        public void clearOverlayMessage() {
            ((GuiAccessor) Minecraft.getInstance().gui).initiative$setOverlayMessageTime(0);
        }
    }
}
