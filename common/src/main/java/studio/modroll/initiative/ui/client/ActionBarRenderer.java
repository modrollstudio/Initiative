package studio.modroll.initiative.ui.client;

import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import studio.modroll.initiative.action.ActionFeedback;
import studio.modroll.initiative.action.BuiltinActions;
import studio.modroll.initiative.api.ActionCost;
import studio.modroll.initiative.client.TextFit;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.hud.HudLayout;
import studio.modroll.initiative.hud.client.TurnOrderHudRenderer;
import studio.modroll.initiative.ui.ActionBarLayout;
import studio.modroll.initiative.ui.ActionUiClientCache;
import studio.modroll.initiative.ui.ActionUiSnapshot;

public final class ActionBarRenderer {

    private static final int CELL_PADDING = 2;
    private static final int BACKGROUND = 0xC0101010;
    private static final int END_TURN_BACKGROUND = 0xC0402A10;
    private static final int UNAVAILABLE_BACKGROUND = 0x90101010;
    private static final int HOVER_BORDER = 0xFFFFFFFF;
    private static final int LABEL = 0xFFFFFFFF;
    private static final int LABEL_UNAVAILABLE = 0xFF808080;
    private static final int SPENT = 0xFF808080;
    private static final int AVAILABLE = 0xFF7FE05A;
    private static final int CLOCK = 0xFFE0C05A;
    private static final int REASON = 0xFFE05A5A;

    private ActionBarRenderer() {}

    public static void renderHud(GuiGraphics graphics) {
        if (VanillaHud.coveredByScreen()) {
            return;
        }
        ActionUiClientCache.current().ifPresent(snapshot -> {
            drawBudget(graphics, snapshot, TurnOrderHudRenderer.top(graphics).budget());
            if (!(Minecraft.getInstance().screen instanceof ActionPanelScreen)) {
                renderButtons(graphics, snapshot, OptionalInt.empty());
            }
        });
    }

    public static void renderButtons(GuiGraphics graphics, ActionUiSnapshot snapshot, OptionalInt hovered) {
        Font font = Minecraft.getInstance().font;
        List<Component> labels = fittedLabels(font, graphics.guiWidth(), snapshot);
        ActionBarLayout layout = layout(font, graphics.guiWidth(), graphics.guiHeight(), labels);
        for (ActionBarLayout.Slot slot : layout.slots()) {
            boolean underMouse = hovered.equals(OptionalInt.of(slot.index()));
            drawCell(graphics, font, snapshot.entries().get(slot.index()), labels.get(slot.index()), slot, underMouse);
        }
    }

    public static ActionBarLayout layout(int screenWidth, int screenHeight, ActionUiSnapshot snapshot) {
        Font font = Minecraft.getInstance().font;
        return layout(font, screenWidth, screenHeight, fittedLabels(font, screenWidth, snapshot));
    }

    public static List<Component> tooltip(ActionUiSnapshot.Entry entry) {
        Component hint = entry.unavailable()
                .<Component>map(status -> Component.translatable(ActionFeedback.rejectionKey(status))
                        .withColor(REASON))
                .orElseGet(() -> cost(entry.cost()).withStyle(ChatFormatting.GRAY));
        return List.of(label(entry.id()), hint);
    }

    public static Component label(ResourceLocation id) {
        return Component.translatableWithFallback(
                "action." + id.getNamespace() + "." + id.getPath(), id.getPath().replace('_', ' '));
    }

    private static ActionBarLayout layout(Font font, int screenWidth, int screenHeight, List<Component> labels) {
        List<Integer> widths = labels.stream()
                .map(label -> font.width(label) + CELL_PADDING * 2)
                .toList();
        return ActionBarLayout.pack(widths, screenWidth, HudLayout.buttonsBottom(screenHeight));
    }

    private static List<Component> fittedLabels(Font font, int screenWidth, ActionUiSnapshot snapshot) {
        List<Component> labels =
                snapshot.entries().stream().map(entry -> label(entry.id())).toList();
        OptionalInt limit =
                ActionBarLayout.labelLimit(labels.stream().map(font::width).toList(), CELL_PADDING, screenWidth);
        if (limit.isEmpty()) {
            return labels;
        }
        return labels.stream()
                .<Component>map(label -> Component.literal(TextFit.shorten(font, label.getString(), limit.getAsInt())))
                .toList();
    }

    private static void drawCell(
            GuiGraphics graphics,
            Font font,
            ActionUiSnapshot.Entry entry,
            Component label,
            ActionBarLayout.Slot slot,
            boolean hovered) {
        int bottom = slot.y() + ActionBarLayout.CELL_HEIGHT;
        graphics.fill(slot.x(), slot.y(), slot.x() + slot.width(), bottom, background(entry));
        if (hovered) {
            graphics.renderOutline(slot.x(), slot.y(), slot.width(), ActionBarLayout.CELL_HEIGHT, HOVER_BORDER);
        }
        int x = slot.x() + (slot.width() - font.width(label)) / 2;
        int y = slot.y() + (ActionBarLayout.CELL_HEIGHT - font.lineHeight) / 2 + 1;
        graphics.drawString(font, label, x, y, entry.isAvailable() ? LABEL : LABEL_UNAVAILABLE);
    }

    private static int background(ActionUiSnapshot.Entry entry) {
        if (!entry.isAvailable()) {
            return UNAVAILABLE_BACKGROUND;
        }
        return entry.id().equals(BuiltinActions.END_TURN) ? END_TURN_BACKGROUND : BACKGROUND;
    }

    private static void drawBudget(GuiGraphics graphics, ActionUiSnapshot snapshot, int y) {
        Font font = Minecraft.getInstance().font;
        ActionUiSnapshot.Budget budget = snapshot.budget();
        Component line = Component.empty()
                .append(pip(budget.action(), "initiative.ui.action"))
                .append(CommonComponents.space())
                .append(pip(budget.bonusAction(), "initiative.ui.bonus_action"))
                .append(CommonComponents.space())
                .append(pip(budget.reaction(), "initiative.ui.reaction"))
                .append(CommonComponents.space())
                .append(Component.translatable(
                                "initiative.ui.movement",
                                format(budget.movementRemaining()),
                                format(budget.movementBudget()))
                        .withColor(budget.movementRemaining() > 0.0 ? AVAILABLE : SPENT))
                .append(CommonComponents.space())
                .append(Component.translatable("initiative.ui.timer", snapshot.turnSecondsRemaining())
                        .withColor(CLOCK));
        graphics.drawString(font, line, (graphics.guiWidth() - font.width(line)) / 2, y, LABEL);
    }

    private static MutableComponent cost(ActionCost cost) {
        return Component.translatable("initiative.ui.cost." + cost.name().toLowerCase(Locale.ROOT));
    }

    private static Component pip(boolean available, String key) {
        return Component.translatable(key).withColor(available ? AVAILABLE : SPENT);
    }

    private static String format(double blocks) {
        return String.format(Locale.ROOT, "%.1f", blocks);
    }
}
