package studio.modroll.initiative.roll.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import studio.modroll.initiative.client.TextFit;
import studio.modroll.initiative.roll.RollAnimation.Emphasis;
import studio.modroll.initiative.roll.RollFrame;

public final class RollAnimationRenderer {

    private static final int DIE_SIZE = 24;
    private static final int DIE_GAP = 4;
    private static final int SIDE_GAP = 14;
    private static final int MARGIN_ABOVE_ACTION_BAR = 96;

    private static final int SHAKE_PIXELS = 1;

    private static final int EDGE_HALF_WIDTH = DIE_SIZE / 4;

    private static final int KEPT_BODY = 0xE8232733;
    private static final int DROPPED_BODY = 0x78232733;
    private static final int KEPT_EDGE = 0xFFE8E8F0;
    private static final int DROPPED_EDGE = 0xFF5A5A66;
    private static final int CRIT_EDGE = 0xFFFFD24A;
    private static final int FUMBLE_EDGE = 0xFFE05252;
    private static final int KEPT_NUMBER = 0xFFFFFFFF;
    private static final int DROPPED_NUMBER = 0xFF8A8A93;
    private static final int ROLLER_NAME = 0xFFC8C8D2;
    private static final int NAME_GAP = 2;
    private static final int MIN_NAME_SPACING = 8;

    private static final int MAX_NAME_WIDTH = 64;
    private static final int NO_LEFT_LIMIT = Integer.MIN_VALUE;
    private static final int NO_RIGHT_LIMIT = Integer.MAX_VALUE;

    private RollAnimationRenderer() {}

    public static void render(GuiGraphics graphics, RollFrame frame) {
        Font font = Minecraft.getInstance().font;
        int x = (graphics.guiWidth() - totalWidth(frame)) / 2;
        int y = graphics.guiHeight() - MARGIN_ABOVE_ACTION_BAR - DIE_SIZE;
        List<List<RollFrame.Die>> sides = sidesInOrder(frame.dice());
        int nameLeftLimit = NO_LEFT_LIMIT;
        for (int index = 0; index < sides.size(); index++) {
            List<RollFrame.Die> side = sides.get(index);
            int sideLeft = x;
            for (RollFrame.Die die : side) {
                drawDie(graphics, font, die, x, y, frame.elapsedTicks());
                x += DIE_SIZE + DIE_GAP;
            }
            int sideRight = x - DIE_GAP;
            boolean lastSide = index == sides.size() - 1;
            int divider = sideRight + SIDE_GAP - SIDE_GAP / 2;
            int nameRightLimit = lastSide ? NO_RIGHT_LIMIT : divider - MIN_NAME_SPACING / 2;
            drawRollerName(graphics, font, side.getLast(), sideLeft, sideRight, y, nameLeftLimit, nameRightLimit);
            nameLeftLimit = divider + MIN_NAME_SPACING / 2;
            x = sideRight + SIDE_GAP;
        }
    }

    private static List<List<RollFrame.Die>> sidesInOrder(List<RollFrame.Die> dice) {
        List<List<RollFrame.Die>> sides = new ArrayList<>();
        for (RollFrame.Die die : dice) {
            boolean sameSideAsBefore =
                    !sides.isEmpty() && sides.getLast().getLast().side() == die.side();
            if (!sameSideAsBefore) {
                sides.add(new ArrayList<>());
            }
            sides.getLast().add(die);
        }
        return sides;
    }

    private static void drawRollerName(
            GuiGraphics graphics,
            Font font,
            RollFrame.Die die,
            int sideLeft,
            int sideRight,
            int top,
            int leftLimit,
            int rightLimit) {
        String name = TextFit.shorten(font, die.roller(), MAX_NAME_WIDTH);
        int width = font.width(name);
        int centred = (sideLeft + sideRight - width) / 2;
        graphics.drawString(
                font,
                name,
                Math.max(leftLimit, Math.min(centred, rightLimit - width)),
                top + DIE_SIZE + NAME_GAP,
                die.side() == RollFrame.Side.ACTOR ? ROLLER_NAME : DROPPED_NUMBER);
    }

    private static int totalWidth(RollFrame frame) {
        List<List<RollFrame.Die>> sides = sidesInOrder(frame.dice());
        int dieCount = frame.dice().size();
        if (dieCount == 0) {
            return 0;
        }
        int gapsWithinSides = dieCount - sides.size();
        int gapsBetweenSides = sides.size() - 1;
        return dieCount * DIE_SIZE + gapsWithinSides * DIE_GAP + gapsBetweenSides * SIDE_GAP;
    }

    private static void drawDie(GuiGraphics graphics, Font font, RollFrame.Die die, int x, int y, int elapsedTicks) {
        int shake = shake(die, elapsedTicks);
        int left = x + shake;
        int top = y + shake;
        drawHexagon(graphics, die, left, top);
        String face = String.valueOf(die.face());
        graphics.drawString(
                font,
                face,
                left + (DIE_SIZE - font.width(face)) / 2,
                top + (DIE_SIZE - font.lineHeight) / 2 + 2,
                die.kept() ? KEPT_NUMBER : DROPPED_NUMBER);
    }

    private static void drawHexagon(GuiGraphics graphics, RollFrame.Die die, int left, int top) {
        int body = die.kept() ? KEPT_BODY : DROPPED_BODY;
        int edge = edge(die);
        for (int row = 0; row < DIE_SIZE; row++) {
            int half = halfWidth(row);
            int rowLeft = left + DIE_SIZE / 2 - half;
            int rowRight = left + DIE_SIZE / 2 + half;
            graphics.fill(rowLeft, top + row, rowRight, top + row + 1, body);
            if (row == 0 || row == DIE_SIZE - 1) {
                graphics.fill(rowLeft, top + row, rowRight, top + row + 1, edge);
            } else {
                graphics.fill(rowLeft, top + row, rowLeft + 1, top + row + 1, edge);
                graphics.fill(rowRight - 1, top + row, rowRight, top + row + 1, edge);
            }
        }
    }

    private static int halfWidth(int row) {
        int distanceFromEnd = Math.min(row, DIE_SIZE - 1 - row);
        return Math.min(DIE_SIZE / 2, EDGE_HALF_WIDTH + distanceFromEnd);
    }

    private static int shake(RollFrame.Die die, int elapsedTicks) {
        if (die.emphasis() == Emphasis.NONE) {
            return 0;
        }
        return elapsedTicks % 2 == 0 ? SHAKE_PIXELS : -SHAKE_PIXELS;
    }

    private static int edge(RollFrame.Die die) {
        if (!die.kept()) {
            return DROPPED_EDGE;
        }
        return switch (die.emphasis()) {
            case CRIT -> CRIT_EDGE;
            case FUMBLE -> FUMBLE_EDGE;
            case NONE -> KEPT_EDGE;
        };
    }
}
