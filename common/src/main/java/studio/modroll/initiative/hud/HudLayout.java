package studio.modroll.initiative.hud;

public final class HudLayout {

    public static final int STRIP_ROW_HEIGHT = 22;
    public static final int STRIP_ROW_GAP = 2;
    public static final int LINE_HEIGHT = 9;

    private static final int MARGIN = 4;
    private static final int GAP = 3;
    private static final int BOSS_BAR_TOP = 12;
    private static final int BOSS_BAR_HEIGHT = 5;
    private static final int BOSS_BAR_STEP = 19;

    // Clears two lines of Checks' roll text, which stack up from vanilla's action bar message to 87 above the bottom.
    private static final int BUTTONS_ABOVE_BOTTOM = 89;

    private HudLayout() {}

    public record Top(int strip, int budget, int dice) {}

    public static Top top(int bossBars, int screenHeight, int stripRows, boolean budget) {
        int strip = bossBars == 0 ? MARGIN : bossBarsBottom(bossBars, screenHeight) + MARGIN;
        int budgetTop = stripRows == 0 ? strip : strip + stripHeight(stripRows) + GAP;
        int dice = budget ? budgetTop + LINE_HEIGHT + GAP : budgetTop;
        return new Top(strip, budgetTop, dice);
    }

    public static int stripHeight(int rows) {
        return rows * STRIP_ROW_HEIGHT + (rows - 1) * STRIP_ROW_GAP;
    }

    public static int buttonsBottom(int screenHeight) {
        return screenHeight - BUTTONS_ABOVE_BOTTOM;
    }

    /** Vanilla's boss bar loop: a bar every 19 pixels from 12 down, stopping a third of the way down the screen. */
    static int bossBarsBottom(int bossBars, int screenHeight) {
        int y = BOSS_BAR_TOP;
        int bottom = 0;
        for (int bar = 0; bar < bossBars; bar++) {
            bottom = y + BOSS_BAR_HEIGHT;
            y += BOSS_BAR_STEP;
            if (y >= screenHeight / 3) {
                break;
            }
        }
        return bottom;
    }
}
