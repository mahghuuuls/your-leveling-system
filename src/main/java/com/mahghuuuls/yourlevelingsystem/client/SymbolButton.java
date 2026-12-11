package com.mahghuuuls.yourlevelingsystem.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

/**
 * A vanilla button (a {@link CompactButton}, so a low one keeps its bottom edge) with a drawn symbol instead of a text label: plus, minus, arrows and three dots. The symbol
 * has an even width and height so it sits exactly in the middle of a button of even size; the
 * constructor fails when it cannot be centered. Drawn in the vanilla label colors, with a shadow.
 */
final class SymbolButton extends CompactButton {

    /** A symbol as filled rectangles {x, y, width, height} inside its own box. */
    enum Symbol {
        PLUS(6, 6, new int[][] {{2, 0, 2, 6}, {0, 2, 6, 2}}),
        MINUS(6, 2, new int[][] {{0, 0, 6, 2}}),
        UP(8, 4, new int[][] {{3, 0, 2, 1}, {2, 1, 4, 1}, {1, 2, 6, 1}, {0, 3, 8, 1}}),
        DOWN(8, 4, new int[][] {{0, 0, 8, 1}, {1, 1, 6, 1}, {2, 2, 4, 1}, {3, 3, 2, 1}}),
        LEFT(4, 8, new int[][] {{0, 3, 1, 2}, {1, 2, 1, 4}, {2, 1, 1, 6}, {3, 0, 1, 8}}),
        RIGHT(4, 8, new int[][] {{0, 0, 1, 8}, {1, 1, 1, 6}, {2, 2, 1, 4}, {3, 3, 1, 2}}),
        /** Three dots: more actions. */
        MORE(10, 2, new int[][] {{0, 0, 2, 2}, {4, 0, 2, 2}, {8, 0, 2, 2}}),
        /** A circle arrow, turning clockwise: Reset. */
        RESET(10, 10, new int[][] {{2, 2, 4, 2}, {1, 3, 1, 2}, {0, 4, 2, 4}, {1, 8, 1, 1}, {2, 8, 6, 2}, {8, 8, 1, 1},
                {8, 5, 2, 3}, {6, 0, 1, 6}, {7, 1, 1, 4}, {8, 2, 1, 2}});

        final int width;
        final int height;
        final int[][] rects;

        Symbol(int width, int height, int[][] rects) {
            this.width = width;
            this.height = height;
            this.rects = rects;
        }
    }

    private final Symbol symbol;

    SymbolButton(int id, int x, int y, int width, int height, Symbol symbol) {
        super(id, x, y, width, height, "");
        if ((width - symbol.width) % 2 != 0 || (height - symbol.height) % 2 != 0) {
            throw new IllegalArgumentException("A " + symbol.width + "x" + symbol.height + " " + symbol
                    + " cannot be centered on a " + width + "x" + height + " button");
        }
        this.symbol = symbol;
    }

    /** The symbol's left edge inside the button: the free space is the same on both sides. */
    static int offset(int size, int symbolSize) {
        return (size - symbolSize) / 2;
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        super.drawButton(mc, mouseX, mouseY, partialTicks);
        if (!visible) {
            return;
        }
        int color = !enabled ? 0xA0A0A0 : hovered ? 0xFFFFA0 : 0xE0E0E0;
        int shadow = (color & 0xFCFCFC) >> 2;
        int left = x + offset(width, symbol.width);
        int top = y + offset(height, symbol.height);
        fill(left + 1, top + 1, shadow);
        fill(left, top, color);
    }

    private void fill(int left, int top, int color) {
        for (int[] r : symbol.rects) {
            Gui.drawRect(left + r[0], top + r[1], left + r[0] + r[2], top + r[1] + r[3], 0xFF000000 | color);
        }
    }
}
