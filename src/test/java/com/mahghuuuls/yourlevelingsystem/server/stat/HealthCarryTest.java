package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.integration.EntityAttributeStat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The health set again after a relog, the return from the End or a respawn. */
class HealthCarryTest {

    @Test
    void cutHealthComesBackUpToMaxHealth() {
        assertEquals(22f, HealthCarry.restoredHealth(22f, 20f, 22f, true));
        assertEquals(21f, HealthCarry.restoredHealth(23f, 20f, 21f, true));
    }

    @Test
    void healthIsNeverLoweredAndADeadPlayerIsLeftAlone() {
        assertEquals(20f, HealthCarry.restoredHealth(15f, 20f, 22f, true));
        assertEquals(0f, HealthCarry.restoredHealth(22f, 0f, 22f, false));
    }

    @Test
    void itLooksForTheModifierNameTheAttributeStatsUse() {
        assertEquals(EntityAttributeStat.MODIFIER_NAME, HealthCarry.MODIFIER_NAME);
    }
}
