package studio.modroll.initiative.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.fabric.mixin.BossHealthOverlayAccessor;
import studio.modroll.initiative.fabric.mixin.GuiAccessor;
import studio.modroll.initiative.hud.TurnOrderClientCache;
import studio.modroll.initiative.hud.TurnOrderPayload;
import studio.modroll.initiative.hud.client.TurnOrderHudRenderer;
import studio.modroll.initiative.roll.RollAnimationClientCache;
import studio.modroll.initiative.roll.RollAnimationPayload;
import studio.modroll.initiative.roll.client.RollHud;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.ActionUiPayload;
import studio.modroll.initiative.ui.client.ActionBarRenderer;
import studio.modroll.initiative.ui.client.ActionUiInput;

public final class InitiativeFabricClient implements ClientModInitializer {

    private static final KeyMapping ACTION_PANEL = new KeyMapping(
            "key.initiative.action_panel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.initiative");

    private static final KeyMapping END_TURN = new KeyMapping(
            "key.initiative.end_turn", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, "key.categories.initiative");

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(ACTION_PANEL);
        KeyBindingHelper.registerKeyBinding(END_TURN);
        ActionUiInput.setSender(ClientPlayNetworking::send);
        VanillaHud.setAccess(new LoaderVanillaHud());
        ClientPlayNetworking.registerGlobalReceiver(
                TurnOrderPayload.TYPE, (payload, context) -> TurnOrderClientCache.accept(payload.snapshot()));
        ClientPlayNetworking.registerGlobalReceiver(
                RollAnimationPayload.TYPE,
                (payload, context) -> RollAnimationClientCache.accept(payload.animation(), Util.getMillis()));
        ClientPlayNetworking.registerGlobalReceiver(
                ActionUiPayload.TYPE, (payload, context) -> ActionUiClientCache.accept(payload.snapshot()));
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            TurnOrderClientCache.current().ifPresent(snapshot -> TurnOrderHudRenderer.render(graphics, snapshot));
            ActionBarRenderer.renderHud(graphics);
            RollHud.render(graphics);
        });
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            ActionUiInput.tick(client);
            while (ACTION_PANEL.consumeClick()) {
                ActionUiInput.openPanel();
            }
            while (END_TURN.consumeClick()) {
                ActionUiInput.endTurn();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TurnOrderClientCache.clear();
            ActionUiClientCache.clear();
            ActionUiInput.cancel();
            RollHud.clear();
        });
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
