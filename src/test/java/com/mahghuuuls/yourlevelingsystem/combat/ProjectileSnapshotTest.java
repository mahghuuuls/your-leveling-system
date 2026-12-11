package com.mahghuuuls.yourlevelingsystem.combat;

import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The release bonus a projectile saves and keeps. */
class ProjectileSnapshotTest {

    private static final double EPSILON = 1e-9;

    @Test
    void aProjectileKeepsItsFirstReleaseBonus() {
        ProjectileSnapshot snapshot = new ProjectileSnapshot();
        assertTrue(snapshot.capture(20.0, 1.2, false, "Player2", "minecraft:bow", "minecraft:bow"));
        assertFalse(snapshot.capture(45.0, 1.45, false, "Player2", "minecraft:iron_axe", "minecraft:iron_axe"));
        assertEquals(20.0, snapshot.percent(), EPSILON);
        assertEquals("minecraft:bow", snapshot.item());
    }

    @Test
    void theBonusSurvivesASaveAndAReload() {
        ProjectileSnapshot shot = new ProjectileSnapshot();
        shot.capture(37.5, 1.375, false, "Player2", "spartanweaponry:javelin_iron", "spartan*:javelin_*");

        ProjectileSnapshot reloaded = new ProjectileSnapshot();
        reloaded.read(shot.write());

        assertTrue(reloaded.captured());
        assertEquals(37.5, reloaded.percent(), EPSILON);
        assertEquals(1.375, reloaded.multiplier(), EPSILON);
        assertFalse(reloaded.penalized());
        assertEquals("Player2", reloaded.player());
        assertEquals("spartanweaponry:javelin_iron", reloaded.item());
        assertEquals("spartan*:javelin_*", reloaded.rule());
        assertFalse(reloaded.capture(0.5, 1.005, false, "Player3", "minecraft:bow", "minecraft:bow"), "a reload must not take a new bonus");
    }

    @Test
    void aPenaltySurvivesASaveAndAReload() {
        ProjectileSnapshot shot = new ProjectileSnapshot();
        shot.capture(0, 0.5, true, "Player2", "minecraft:bow", "minecraft:bow");
        ProjectileSnapshot reloaded = new ProjectileSnapshot();
        reloaded.read(shot.write());
        assertTrue(reloaded.captured());
        assertTrue(reloaded.penalized());
        assertEquals(0.5, reloaded.multiplier(), EPSILON);
        assertEquals(0.0, reloaded.percent(), EPSILON);
    }

    @Test
    void aProjectileSavedBeforeRequirementsKeepsItsBonusAsTheMultiplier() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("Bonus", 20.0);
        tag.setString("Player", "Player2");
        ProjectileSnapshot reloaded = new ProjectileSnapshot();
        reloaded.read(tag);
        assertTrue(reloaded.captured());
        assertFalse(reloaded.penalized());
        assertEquals(1.2, reloaded.multiplier(), EPSILON);
    }

    @Test
    void aBadSavedMultiplierGivesNoEffect() {
        for (double bad : new double[] {Double.NaN, Double.NEGATIVE_INFINITY, -0.5}) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("Bonus", 0);
            tag.setDouble("Multiplier", bad);
            ProjectileSnapshot reloaded = new ProjectileSnapshot();
            reloaded.read(tag);
            assertFalse(reloaded.captured(), "multiplier " + bad);
        }
    }

    @Test
    void aProjectileWithoutABonusSavesNothing() {
        ProjectileSnapshot none = new ProjectileSnapshot();
        assertTrue(none.write().isEmpty());
        ProjectileSnapshot reloaded = new ProjectileSnapshot();
        reloaded.read(none.write());
        assertFalse(reloaded.captured());
        assertEquals(0.0, reloaded.percent(), EPSILON);
    }

    @Test
    void aBadSavedBonusGivesNoBonus() {
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, -5.0}) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("Bonus", bad);
            ProjectileSnapshot reloaded = new ProjectileSnapshot();
            reloaded.read(tag);
            assertFalse(reloaded.captured(), "bonus " + bad);
        }
        NBTTagCompound wrongType = new NBTTagCompound();
        wrongType.setString("Bonus", "20");
        ProjectileSnapshot reloaded = new ProjectileSnapshot();
        reloaded.read(wrongType);
        assertFalse(reloaded.captured());
    }
}
