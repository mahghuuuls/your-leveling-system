package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.integration.backstabworks.BackstabworksStats;
import com.mahghuuuls.yourlevelingsystem.integration.flasks.FlaskStats;
import com.mahghuuuls.yourlevelingsystem.integration.stealthworks.StealthPoints;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The stat IDs packs write in their mappings; a changed ID would skip a pack's mapping. */
class StatIdsTest {

    @Test
    void theStatIdsPacksMapToNeverChange() {
        String[] ids = {"everfillingflasks:healing", "everfillingflasks:drink_speed", "everfillingflasks:hit_threshold",
                "everfillingflasks:recharge_speed", "everfillingflasks:max_charges"};
        for (int i = 0; i < ids.length; i++) {
            assertEquals(ids[i], FlaskStats.SPECS.get(i).id());
        }
        assertEquals("backstabworks:backstab_damage", BackstabworksStats.BACKSTAB_DAMAGE_ID);
        assertEquals("backstabworks.backstabDamage", BackstabworksStats.BACKSTAB_DAMAGE_ATTRIBUTE);
        assertEquals("stealthworks:stealth_points", StealthPoints.STAT_ID);
    }
}
