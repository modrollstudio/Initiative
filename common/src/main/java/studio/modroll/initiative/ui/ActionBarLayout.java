package studio.modroll.initiative.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import studio.modroll.initiative.hud.TurnOrderLayout;

public record ActionBarLayout(List<Slot> slots, int top) {

    public static final int CELL_HEIGHT = 20;
    private static final int CELL_GAP = 2;
    private static final int ROW_GAP = 2;
    private static final int SIDE_MARGIN = 4;

    public record Slot(int index, int x, int y, int width) {

        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + CELL_HEIGHT;
        }
    }

    public static ActionBarLayout pack(List<Integer> cellWidths, int screenWidth, int bottom) {
        List<TurnOrderLayout.Row> rows = TurnOrderLayout.pack(cellWidths, screenWidth - SIDE_MARGIN * 2, CELL_GAP)
                .rows();
        int gapsBetweenRows = rows.size() - 1;
        int top = bottom - rows.size() * CELL_HEIGHT - gapsBetweenRows * ROW_GAP;
        List<Slot> slots = new ArrayList<>();
        int y = top;
        for (TurnOrderLayout.Row row : rows) {
            int x = (screenWidth - row.width()) / 2;
            for (int index = row.firstIndex(); index < row.firstIndex() + row.count(); index++) {
                slots.add(new Slot(index, x, y, cellWidths.get(index)));
                x += cellWidths.get(index) + CELL_GAP;
            }
            y += CELL_HEIGHT + ROW_GAP;
        }
        return new ActionBarLayout(List.copyOf(slots), top);
    }

    public OptionalInt slotAt(double mouseX, double mouseY) {
        return slots.stream()
                .filter(slot -> slot.contains(mouseX, mouseY))
                .mapToInt(Slot::index)
                .findFirst();
    }
}
