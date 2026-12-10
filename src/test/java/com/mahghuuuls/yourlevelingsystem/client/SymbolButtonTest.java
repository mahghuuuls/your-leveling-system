package com.mahghuuuls.yourlevelingsystem.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SymbolButtonTest {

    @Test
    void everySymbolIsCenteredWithEqualSpaceOnBothSides() {
        for (SymbolButton.Symbol symbol : SymbolButton.Symbol.values()) {
            for (int size : new int[] {14, 20}) {
                int left = SymbolButton.offset(size, symbol.width);
                assertEquals(left, size - left - symbol.width, symbol + " across " + size);
                int top = SymbolButton.offset(size, symbol.height);
                assertEquals(top, size - top - symbol.height, symbol + " down " + size);
            }
        }
    }

    @Test
    void everySymbolIsItsOwnMirrorOrItsPartnersMirror() {
        assertTrue(mirrorX(grid(SymbolButton.Symbol.PLUS)).equals(grid(SymbolButton.Symbol.PLUS)));
        assertTrue(mirrorY(grid(SymbolButton.Symbol.PLUS)).equals(grid(SymbolButton.Symbol.PLUS)));
        assertTrue(mirrorX(grid(SymbolButton.Symbol.MINUS)).equals(grid(SymbolButton.Symbol.MINUS)));
        assertTrue(mirrorX(grid(SymbolButton.Symbol.UP)).equals(grid(SymbolButton.Symbol.UP)));
        assertTrue(mirrorY(grid(SymbolButton.Symbol.UP)).equals(grid(SymbolButton.Symbol.DOWN)));
        assertTrue(mirrorY(grid(SymbolButton.Symbol.LEFT)).equals(grid(SymbolButton.Symbol.LEFT)));
        assertTrue(mirrorX(grid(SymbolButton.Symbol.LEFT)).equals(grid(SymbolButton.Symbol.RIGHT)));
        assertTrue(mirrorX(grid(SymbolButton.Symbol.MORE)).equals(grid(SymbolButton.Symbol.MORE)));
    }

    private static String grid(SymbolButton.Symbol symbol) {
        boolean[][] cells = new boolean[symbol.height][symbol.width];
        for (int[] r : symbol.rects) {
            for (int y = r[1]; y < r[1] + r[3]; y++) {
                for (int x = r[0]; x < r[0] + r[2]; x++) {
                    cells[y][x] = true;
                }
            }
        }
        StringBuilder text = new StringBuilder();
        for (boolean[] row : cells) {
            for (boolean cell : row) {
                text.append(cell ? '#' : '.');
            }
            text.append('\n');
        }
        return text.toString();
    }

    private static String mirrorX(String grid) {
        StringBuilder text = new StringBuilder();
        for (String row : grid.split("\n")) {
            text.append(new StringBuilder(row).reverse()).append('\n');
        }
        return text.toString();
    }

    private static String mirrorY(String grid) {
        String[] rows = grid.split("\n");
        StringBuilder text = new StringBuilder();
        for (int i = rows.length - 1; i >= 0; i--) {
            text.append(rows[i]).append('\n');
        }
        return text.toString();
    }
}
