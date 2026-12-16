package studio.modroll.initiative.roll.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.RollAnimationConfig;
import studio.modroll.initiative.hud.client.TurnOrderHudRenderer;
import studio.modroll.initiative.roll.RollAnimationClientCache;
import studio.modroll.initiative.roll.RollReadoutHold;

public final class RollHud {

    private RollHud() {}

    public static void render(GuiGraphics graphics) {
        RollAnimationConfig config = InitiativeConfig.rollAnimation();
        long now = Util.getMillis();
        RollAnimationClientCache.frame(now, config)
                .filter(frame -> !VanillaHud.coveredByScreen())
                .ifPresent(frame -> RollAnimationRenderer.render(
                        graphics, frame, TurnOrderHudRenderer.top(graphics).dice()));
        RollReadoutHold.release(now, config)
                .ifPresent(line -> Minecraft.getInstance().gui.setOverlayMessage(line, false));
    }

    public static void clear() {
        RollAnimationClientCache.clear();
        RollReadoutHold.clear();
    }
}
