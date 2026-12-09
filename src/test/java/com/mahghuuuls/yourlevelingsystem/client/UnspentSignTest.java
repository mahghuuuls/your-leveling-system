package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnspentSignTest {

    /** Level 3 with 1 point per level: a budget of 2. */
    private static PlayerStateMessage state(int spentInStrength) {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {100, 100, 100}, 3, 0, 1);
        Allocation applied = spentInStrength == 0 ? Allocation.empty() : Allocation.of(Collections.singletonMap("strength", spentInStrength));
        return new PlayerStateMessage(rules.progress(200), applied, PresetList.empty(), Favorites.none(), 0, 0);
    }

    @Test
    void oneUnspentPointShowsTheSignAndSpendingItHidesIt() {
        PlayerStateMessage oneLeft = state(1);
        assertEquals(1, oneLeft.unspent());
        assertTrue(UnspentSign.shows(true, oneLeft));
        assertEquals(UnspentSign.ONE, UnspentSign.key(oneLeft.unspent()));
        assertFalse(UnspentSign.shows(true, state(2)));
    }

    @Test
    void theSettingOffOrNoStateYetNeverShowsTheSign() {
        assertFalse(UnspentSign.shows(false, state(0)));
        assertFalse(UnspentSign.shows(true, null));
        assertEquals(UnspentSign.MANY, UnspentSign.key(2));
    }
}
