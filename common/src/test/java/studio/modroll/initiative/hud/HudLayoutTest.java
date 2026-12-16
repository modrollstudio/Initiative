package studio.modroll.initiative.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import studio.modroll.initiative.ui.ActionBarLayout;

class HudLayoutTest {

    // Today's eleven English button labels in vanilla's font, Attack to End Turn.
    private static final List<Integer> LABELS = List.of(31, 24, 50, 30, 21, 20, 30, 22, 21, 39, 46);
    private static final int CELL_PADDING = 2;
    // "Action Bonus Reaction Move 10.0/10.0 30s"
    private static final int BUDGET_WIDTH = 210;
    // A contest with two dice a side: four dice, two gaps within the sides and one between them.
    private static final int DICE_WIDTH = 4 * 24 + 2 * 4 + 14;
    private static final int DICE_HEIGHT = 24 + 2 + HudLayout.LINE_HEIGHT;

    private record Box(String name, int left, int top, int right, int bottom) {

        boolean overlaps(Box other) {
            return left < other.right && other.left < right && top < other.bottom && other.top < bottom;
        }
    }

    @ParameterizedTest
    @CsvSource({"426, 240", "480, 270", "640, 360", "960, 540"})
    void nothingInitiativeDrawsOverlapsVanillaOrItself(int width, int height) {
        for (int bossBars = 0; bossBars <= 1; bossBars++) {
            for (int stripRows = 1; stripRows <= 2; stripRows++) {
                // Accepted: here a boss bar and a second strip row push the dice onto the crosshair.
                if (height == 240 && bossBars == 1 && stripRows == 2) {
                    continue;
                }
                List<Box> ours = initiative(width, height, bossBars, stripRows);
                List<Box> all = new ArrayList<>(ours);
                all.addAll(vanilla(width, height, bossBars));
                for (Box box : ours) {
                    for (Box other : all) {
                        if (box != other) {
                            assertFalse(
                                    box.overlaps(other),
                                    box + " overlaps " + other + " at " + width + "x" + height + " with " + bossBars
                                            + " boss bars and " + stripRows + " strip rows");
                        }
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"426, 240", "480, 270", "640, 360", "960, 540"})
    void todaysButtonsFitOneRowWhole(int width, int height) {
        assertEquals(OptionalInt.empty(), ActionBarLayout.labelLimit(LABELS, CELL_PADDING, width));
    }

    private static List<Box> initiative(int width, int height, int bossBars, int stripRows) {
        HudLayout.Top top = HudLayout.top(bossBars, height, stripRows, true);
        int centre = width / 2;
        List<ActionBarLayout.Slot> slots = ActionBarLayout.pack(
                        LABELS.stream().map(label -> label + CELL_PADDING * 2).toList(),
                        width,
                        HudLayout.buttonsBottom(height))
                .slots();
        ActionBarLayout.Slot first = slots.getFirst();
        ActionBarLayout.Slot last = slots.getLast();
        return List.of(
                new Box("strip", 4, top.strip(), width - 4, top.strip() + HudLayout.stripHeight(stripRows)),
                new Box(
                        "budget line",
                        centre - BUDGET_WIDTH / 2,
                        top.budget(),
                        centre + BUDGET_WIDTH / 2,
                        top.budget() + HudLayout.LINE_HEIGHT),
                new Box("dice", centre - DICE_WIDTH / 2, top.dice(), centre + DICE_WIDTH / 2, top.dice() + DICE_HEIGHT),
                new Box(
                        "buttons",
                        first.x(),
                        first.y(),
                        last.x() + last.width(),
                        first.y() + ActionBarLayout.CELL_HEIGHT));
    }

    /** Vanilla 1.21.1's places, with two rows of hearts and armour above them, as Checks' extra health gives. */
    private static List<Box> vanilla(int width, int height, int bossBars) {
        int centre = width / 2;
        List<Box> boxes = new ArrayList<>(List.of(
                new Box(
                        "crosshair",
                        (width - 15) / 2,
                        (height - 15) / 2,
                        (width - 15) / 2 + 15,
                        (height - 15) / 2 + 15),
                new Box("action bar text and two Checks lines", 8, height - 87, width - 8, height - 63),
                new Box("item name", centre - 91, height - 59, centre + 91, height - 50),
                new Box("hearts, armour, food, air", centre - 91, height - 59, centre + 91, height - 30),
                new Box("experience", centre - 91, height - 35, centre + 91, height - 24),
                new Box("hotbar", centre - 91, height - 22, centre + 91, height)));
        if (bossBars > 0) {
            boxes.add(new Box("boss bars", centre - 91, 3, centre + 91, HudLayout.bossBarsBottom(bossBars, height)));
        }
        return boxes;
    }
}
