package com.mahghuuuls.yourlevelingsystem.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.List;

/**
 * Hover text for a screen control in the vanilla style: the control's name in white, what it does
 * in gray, and, when the control is unavailable, why in red.
 */
final class HoverText {

    /** The widest a hover line may be, in GUI pixels. */
    static final int WIDTH = 200;

    private HoverText() {
    }

    /**
     * The lines for a control: the title, then the red reason (why it is unavailable, read first;
     * null when it is available), then the gray detail. The reason and the detail are wrapped to
     * {@code width}; the title is one line. Give a width that fits beside the pointer on either side of the screen,
     * so the game does not wrap the lines a second time.
     */
    static List<String> of(FontRenderer font, String title, String detail, String reason, int width) {
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + title);
        if (reason != null && !reason.isEmpty()) {
            for (String line : font.listFormattedStringToWidth(reason, width)) {
                lines.add(TextFormatting.RED + line);
            }
        }
        if (detail != null && !detail.isEmpty()) {
            for (String line : font.listFormattedStringToWidth(detail, width)) {
                lines.add(TextFormatting.GRAY + line);
            }
        }
        return lines;
    }

    /** The widest hover that fits beside the pointer on either side of a screen {@code screenWidth} wide. */
    static int widthFor(int screenWidth) {
        return Math.max(100, Math.min(WIDTH, screenWidth / 2 - 20));
    }
}
