package studio.modroll.initiative.ui.client;

import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import studio.modroll.initiative.ui.ActionBarLayout;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.ActionUiSnapshot;

public final class ActionPanelScreen extends Screen {

    ActionPanelScreen() {
        super(Component.translatable("initiative.ui.panel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void tick() {
        if (ActionUiClientCache.current().isEmpty()) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Optional<ActionUiSnapshot> snapshot = ActionUiClientCache.current();
        if (snapshot.isEmpty()) {
            return;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        OptionalInt hovered = hovered(snapshot.get(), mouseX, mouseY);
        ActionBarRenderer.renderButtons(graphics, snapshot.get(), hovered);
        if (hovered.isPresent()) {
            graphics.renderComponentTooltip(
                    font, ActionBarRenderer.tooltip(snapshot.get().entries().get(hovered.getAsInt())), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Optional<ActionUiSnapshot> snapshot = ActionUiClientCache.current();
        OptionalInt index = snapshot.isPresent() ? hovered(snapshot.get(), mouseX, mouseY) : OptionalInt.empty();
        if (index.isEmpty()) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        ActionUiInput.choose(snapshot.get().entries().get(index.getAsInt()));
        return true;
    }

    private OptionalInt hovered(ActionUiSnapshot snapshot, double mouseX, double mouseY) {
        ActionBarLayout layout = ActionBarRenderer.layout(width, height, snapshot);
        return layout.slotAt(mouseX, mouseY);
    }
}
