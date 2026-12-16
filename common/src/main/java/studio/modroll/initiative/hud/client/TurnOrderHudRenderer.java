package studio.modroll.initiative.hud.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import studio.modroll.initiative.client.TextFit;
import studio.modroll.initiative.client.VanillaHud;
import studio.modroll.initiative.hud.HudLayout;
import studio.modroll.initiative.hud.TurnOrderClientCache;
import studio.modroll.initiative.hud.TurnOrderLayout;
import studio.modroll.initiative.hud.TurnOrderSnapshot;
import studio.modroll.initiative.ui.ActionUiClientCache;

public final class TurnOrderHudRenderer {

    private static final int SIDE_MARGIN = 4;
    private static final int CELL_PADDING = 3;
    private static final int CELL_GAP = 2;
    private static final int ICON_SIZE = 16;
    private static final int ICON_TEXT_GAP = 3;
    private static final int MAX_NAME_WIDTH = 54;
    private static final int BACKGROUND = 0x90101010;
    private static final int HIGHLIGHT_BACKGROUND = 0xC0355E2B;
    private static final int HIGHLIGHT_BORDER = 0xFF7FE05A;
    private static final int NAME_COLOR = 0xFFFFFFFF;

    private TurnOrderHudRenderer() {}

    public static void render(GuiGraphics graphics, TurnOrderSnapshot snapshot) {
        if (snapshot.isEmpty() || VanillaHud.coveredByScreen()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        List<String> names = names(font, snapshot);
        List<Integer> widths = widths(font, names);
        int y = top(graphics).strip();
        for (TurnOrderLayout.Row row : rows(graphics, widths)) {
            int x = (graphics.guiWidth() - row.width()) / 2;
            for (int index = row.firstIndex(); index < row.firstIndex() + row.count(); index++) {
                TurnOrderSnapshot.Entry entry = snapshot.entries().get(index);
                boolean acting = entry.entityId() == snapshot.currentActorId();
                drawCell(
                        graphics,
                        font,
                        entry,
                        names.get(index),
                        x,
                        y,
                        widths.get(index),
                        HudLayout.STRIP_ROW_HEIGHT,
                        acting);
                x += widths.get(index) + CELL_GAP;
            }
            y += HudLayout.STRIP_ROW_HEIGHT + HudLayout.STRIP_ROW_GAP;
        }
    }

    public static HudLayout.Top top(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int rows = TurnOrderClientCache.current()
                .filter(snapshot -> !snapshot.isEmpty())
                .map(snapshot ->
                        rows(graphics, widths(font, names(font, snapshot))).size())
                .orElse(0);
        return HudLayout.top(
                VanillaHud.bossBars(),
                graphics.guiHeight(),
                rows,
                ActionUiClientCache.current().isPresent());
    }

    private static List<TurnOrderLayout.Row> rows(GuiGraphics graphics, List<Integer> widths) {
        return TurnOrderLayout.pack(widths, graphics.guiWidth() - SIDE_MARGIN * 2, CELL_GAP)
                .rows();
    }

    private static List<String> names(Font font, TurnOrderSnapshot snapshot) {
        List<String> names = new ArrayList<>();
        for (TurnOrderSnapshot.Entry entry : snapshot.entries()) {
            names.add(label(font, entry, snapshot));
        }
        return names;
    }

    private static List<Integer> widths(Font font, List<String> names) {
        return names.stream().map(name -> cellWidth(font, name)).toList();
    }

    private static String label(Font font, TurnOrderSnapshot.Entry entry, TurnOrderSnapshot snapshot) {
        String name = TextFit.shorten(font, entry.displayName(), MAX_NAME_WIDTH);
        if (entry.entityId() != snapshot.currentActorId()) {
            return name;
        }
        return name + " " + snapshot.secondsRemaining() + "s";
    }

    private static int cellWidth(Font font, String name) {
        return CELL_PADDING + ICON_SIZE + ICON_TEXT_GAP + font.width(name) + CELL_PADDING;
    }

    private static void drawCell(
            GuiGraphics graphics,
            Font font,
            TurnOrderSnapshot.Entry entry,
            String name,
            int x,
            int y,
            int width,
            int height,
            boolean acting) {
        graphics.fill(x, y, x + width, y + height, acting ? HIGHLIGHT_BACKGROUND : BACKGROUND);
        if (acting) {
            graphics.renderOutline(x, y, width, height, HIGHLIGHT_BORDER);
        }
        drawIcon(graphics, entry, x + CELL_PADDING, y + CELL_PADDING);
        int textY = y + (height - font.lineHeight) / 2 + 1;
        graphics.drawString(font, name, x + CELL_PADDING + ICON_SIZE + ICON_TEXT_GAP, textY, NAME_COLOR);
    }

    private static void drawIcon(GuiGraphics graphics, TurnOrderSnapshot.Entry entry, int x, int y) {
        if (entry.isPlayer()) {
            if (Minecraft.getInstance().level != null
                    && Minecraft.getInstance().level.getEntity(entry.entityId())
                            instanceof AbstractClientPlayer player) {
                PlayerFaceRenderer.draw(graphics, player.getSkin(), x, y, ICON_SIZE);
            }
            return;
        }
        ItemStack egg = spawnEgg(entry.entityTypeId());
        if (!egg.isEmpty()) {
            graphics.renderItem(egg, x, y);
        }
    }

    private static ItemStack spawnEgg(String entityTypeId) {
        ResourceLocation id = ResourceLocation.tryParse(entityTypeId);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        return BuiltInRegistries.ENTITY_TYPE
                .getOptional(id)
                .map(SpawnEggItem::byId)
                .<ItemStack>map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
    }
}
