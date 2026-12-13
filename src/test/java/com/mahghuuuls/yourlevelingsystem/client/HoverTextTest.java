package com.mahghuuuls.yourlevelingsystem.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HoverTextTest {

    @Test
    void theHoverWidthFitsBesideThePointerAndStaysBetween100And200() {
        assertEquals(200, HoverText.widthFor(854));
        assertEquals(193, HoverText.widthFor(427));
        assertEquals(140, HoverText.widthFor(320));
        assertEquals(100, HoverText.widthFor(200));
    }
}
