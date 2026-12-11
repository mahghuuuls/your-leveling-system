package com.mahghuuuls.yourlevelingsystem.server.stat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Keeps a player's health when a stat raises max health. Vanilla loads the saved health, and copies
 * it on the return from the End, before this mod adds its modifiers, so health above the vanilla max
 * is cut. The health is kept in the player's Forge data at logout or copy, and set again after the
 * contributions are back.
 */
public final class HealthCarry {

    static final String KEY = "yourlevelingsystem:health";

    private HealthCarry() {
    }

    /** Keeps {@code health} for {@link #restore}; it is saved with the player. */
    public static void remember(EntityPlayer player, float health) {
        player.getEntityData().setFloat(KEY, health);
    }

    /** Sets the kept health again, at most max health, and forgets it. Call after the contributions. */
    public static void restore(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(KEY)) {
            return;
        }
        float kept = data.getFloat(KEY);
        data.removeTag(KEY);
        float health = restoredHealth(kept, player.getHealth(), player.getMaxHealth(), player.isEntityAlive());
        if (health > player.getHealth()) {
            player.setHealth(health);
        }
    }

    /** The health to set: never lower than now, never above max, and never for a dead player. */
    static float restoredHealth(float kept, float current, float max, boolean alive) {
        if (!alive || kept <= current) {
            return current;
        }
        return Math.min(kept, max);
    }
}
