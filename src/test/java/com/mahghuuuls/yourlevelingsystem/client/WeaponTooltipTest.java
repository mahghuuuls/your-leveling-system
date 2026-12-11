package com.mahghuuuls.yourlevelingsystem.client;

import net.minecraft.util.text.TextFormatting;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the weapon hover lays out its entries. */
class WeaponTooltipTest {

    private static String plain(String text) {
        return TextFormatting.getTextWithoutFormattingCodes(text);
    }

    @Test
    void entriesShareALineAfterTheLabel() {
        List<String> lines = WeaponTooltip.wrap("Scaling:", Arrays.asList("Str B", "Dex D"));
        assertEquals(1, lines.size());
        assertEquals("Scaling: Str B, Dex D", plain(lines.get(0)));
    }

    @Test
    void moreThanFourEntriesGoOnAnIndentedLine() {
        List<String> lines = WeaponTooltip.wrap("Scaling:", Arrays.asList("A S", "B A", "C B", "D C", "E D", "F E"));
        assertEquals(2, lines.size());
        assertEquals("Scaling: A S, B A, C B, D C", plain(lines.get(0)));
        assertEquals("  E D, F E", plain(lines.get(1)));
    }

    @Test
    void noEntriesGiveNoLine() {
        assertTrue(WeaponTooltip.wrap("Requires:", Collections.<String>emptyList()).isEmpty());
    }
}
