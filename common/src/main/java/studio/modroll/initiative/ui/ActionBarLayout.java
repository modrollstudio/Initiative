package studio.modroll.initiative.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

public record ActionBarLayout(List<Slot> slots) {

    public static final int CELL_HEIGHT = 20;
    private static final int CELL_GAP = 2;
    private static final int SIDE_MARGIN = 4;

    public record Slot(int index, int x, int y, int width) {

        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + CELL_HEIGHT;
        }
    }

    public static ActionBarLayout pack(List<Integer> cellWidths, int screenWidth, int bottom) {
        int rowWidth = cellWidths.stream().mapToInt(Integer::intValue).sum() + gaps(cellWidths.size());
        int x = (screenWidth - rowWidth) / 2;
        int y = bottom - CELL_HEIGHT;
        List<Slot> slots = new ArrayList<>();
        for (int index = 0; index < cellWidths.size(); index++) {
            slots.add(new Slot(index, x, y, cellWidths.get(index)));
            x += cellWidths.get(index) + CELL_GAP;
        }
        return new ActionBarLayout(List.copyOf(slots));
    }

    /** The widest a label may be for the row to fit the screen, or empty when every label fits whole. */
    public static OptionalInt labelLimit(List<Integer> labelWidths, int padding, int screenWidth) {
        int room = screenWidth - SIDE_MARGIN * 2 - gaps(labelWidths.size()) - labelWidths.size() * padding * 2;
        int widest = labelWidths.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (labelsWidth(labelWidths, widest) <= room) {
            return OptionalInt.empty();
        }
        int limit = widest;
        while (limit > 1 && labelsWidth(labelWidths, limit) > room) {
            limit--;
        }
        return OptionalInt.of(limit);
    }

    private static int labelsWidth(List<Integer> labelWidths, int limit) {
        return labelWidths.stream().mapToInt(width -> Math.min(width, limit)).sum();
    }

    private static int gaps(int cells) {
        return Math.max(0, cells - 1) * CELL_GAP;
    }

    public OptionalInt slotAt(double mouseX, double mouseY) {
        return slots.stream()
                .filter(slot -> slot.contains(mouseX, mouseY))
                .mapToInt(Slot::index)
                .findFirst();
    }
}
