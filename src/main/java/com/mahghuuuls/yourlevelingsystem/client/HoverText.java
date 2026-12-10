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

    /** The lines for a control; {@code reason} is null when the control is available. */
    static List<String> of(FontRenderer font, String title, String detail, String reason) {
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + title);
        if (detail != null && !detail.isEmpty()) {
            for (String line : font.listFormattedStringToWidth(detail, WIDTH)) {
                lines.add(TextFormatting.GRAY + line);
            }
        }
        if (reason != null && !reason.isEmpty()) {
            for (String line : font.listFormattedStringToWidth(reason, WIDTH)) {
                lines.add(TextFormatting.RED + line);
            }
        }
        return lines;
    }
}
