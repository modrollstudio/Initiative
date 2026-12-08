package studio.modroll.initiative.client;

import net.minecraft.client.gui.Font;

public final class TextFit {

    private static final String ELLIPSIS = "…";

    private TextFit() {}

    public static String shorten(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, maxWidth - font.width(ELLIPSIS)) + ELLIPSIS;
    }
}
