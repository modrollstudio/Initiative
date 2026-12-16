package studio.modroll.initiative.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class ActionBarLayoutTest {

    @Test
    void oneRowIsCentered() {
        ActionBarLayout layout = ActionBarLayout.pack(List.of(40, 40), 200, 180);
        assertEquals(2, layout.slots().size());
        ActionBarLayout.Slot first = layout.slots().get(0);
        ActionBarLayout.Slot second = layout.slots().get(1);
        assertEquals(first.x(), 200 - (second.x() + second.width()), "the row is centered on the screen");
        assertEquals(first.x() + first.width() + 2, second.x());
        assertEquals(first.y(), second.y());
        assertEquals(180 - ActionBarLayout.CELL_HEIGHT, first.y());
    }

    @Test
    void labelsThatFitAreNotShortened() {
        assertEquals(OptionalInt.empty(), ActionBarLayout.labelLimit(List.of(30, 40), 2, 200));
    }

    @Test
    void aRowTooWideForTheScreenShortensOnlyTheLongestLabels() {
        List<Integer> labels = List.of(20, 60, 60);
        OptionalInt limit = ActionBarLayout.labelLimit(labels, 2, 140);
        assertEquals(OptionalInt.of(48), limit);
        int cells = labels.stream()
                .mapToInt(width -> Math.min(width, limit.getAsInt()) + 4)
                .sum();
        assertTrue(cells + 4 <= 140 - 8, "the shortened row fits between the side margins");
    }

    @Test
    void hitTestFindsTheSlotUnderTheCursor() {
        ActionBarLayout layout = ActionBarLayout.pack(List.of(40, 40), 200, 180);
        ActionBarLayout.Slot second = layout.slots().get(1);
        assertEquals(OptionalInt.of(1), layout.slotAt(second.x() + 1, second.y() + 1));
        assertEquals(OptionalInt.empty(), layout.slotAt(second.x() + 41, second.y() + 1));
        assertEquals(OptionalInt.empty(), layout.slotAt(second.x() + 1, second.y() - 1));
    }
}
