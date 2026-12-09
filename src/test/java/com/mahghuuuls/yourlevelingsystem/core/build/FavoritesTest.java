package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavoritesTest {

    @Test
    void anAvailableStatIsPinnedAtTheEndAndUnpinnedByASecondToggle() {
        Favorites pinned = Favorites.of(Arrays.asList("a:one")).toggle("b:two", true);
        assertEquals(Arrays.asList("a:one", "b:two"), pinned.asList());
        Favorites unpinned = pinned.toggle("a:one", true);
        assertEquals(Arrays.asList("b:two"), unpinned.asList());
    }

    @Test
    void anUnavailableStatIsNotPinnedButAPinnedOneCanAlwaysBeUnpinned() {
        Favorites none = Favorites.none();
        assertSame(none, none.toggle("gone:stat", false));
        Favorites kept = Favorites.of(Arrays.asList("gone:stat"));
        assertEquals(0, kept.toggle("gone:stat", false).size());
    }

    @Test
    void savedListsDropBlanksAndRepeatsAndStopAtTheLimit() {
        List<String> ids = new ArrayList<String>();
        ids.add("");
        ids.add(null);
        for (int i = 0; i < Favorites.MAX + 5; i++) {
            ids.add("s:" + i);
            ids.add("s:" + i);
        }
        Favorites favorites = Favorites.of(ids);
        assertEquals(Favorites.MAX, favorites.size());
        assertEquals("s:0", favorites.asList().get(0));
        assertSame(favorites, favorites.toggle("new:stat", true));
        assertFalse(favorites.contains("new:stat"));
        assertTrue(favorites.contains("s:63"));
    }
}
