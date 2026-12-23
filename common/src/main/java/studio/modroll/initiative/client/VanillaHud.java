package studio.modroll.initiative.client;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import studio.modroll.initiative.ui.client.ActionPanelScreen;

/** Vanilla HUD state behind private fields, which each loader reads through its own accessor mixins. */
public final class VanillaHud {

    public interface Access {
        int bossBars();

        /** The action bar message, while vanilla still shows it. */
        Optional<Component> overlayMessage();

        void clearOverlayMessage();
    }

    private static Access access;

    private VanillaHud() {}

    public static void setAccess(Access loaderAccess) {
        access = loaderAccess;
    }

    public static int bossBars() {
        return access.bossBars();
    }

    public static Optional<Component> overlayMessage() {
        return access.overlayMessage();
    }

    public static void clearOverlayMessage() {
        access.clearOverlayMessage();
    }

    public static boolean coveredByScreen() {
        Screen screen = Minecraft.getInstance().screen;
        return screen != null && !(screen instanceof ChatScreen) && !(screen instanceof ActionPanelScreen);
    }
}
