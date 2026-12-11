package com.mahghuuuls.yourlevelingsystem.server.stat;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Keeps a player's health when this mod raises max health. Vanilla loads the saved health, copies
 * it on the return from the End, and starts a respawned player, all before this mod adds its
 * modifiers, so health above the vanilla max is cut. The health is kept in the player's Forge data
 * at logout or copy, and set again after the contributions are back. A lower max health cuts the
 * health where the modifier changes ({@code EntityAttributeStat}).
 */
public final class HealthCarry {

    static final String KEY = "yourlevelingsystem:health";

    /** The same as {@code EntityAttributeStat.MODIFIER_NAME}; {@code HealthCarryTest} checks it. */
    static final String MODIFIER_NAME = "Your Leveling System";

    private HealthCarry() {
    }

    /** Keeps {@code health} for {@link #afterRefresh}; it is saved with the player. */
    public static void remember(EntityPlayer player, float health) {
        player.getEntityData().setFloat(KEY, health);
    }

    /**
     * Call after the contributions are back. A new life starts at full health; otherwise the kept
     * health is set again, at most max health and never lower than now. Only while this mod raises
     * max health; the kept health is forgotten either way.
     */
    public static void afterRefresh(EntityPlayer player, boolean newLife) {
        NBTTagCompound data = player.getEntityData();
        boolean kept = data.hasKey(KEY);
        float keptHealth = data.getFloat(KEY);
        data.removeTag(KEY);
        if (!raisesMaxHealth(player)) {
            return;
        }
        float target = newLife ? player.getMaxHealth() : kept ? keptHealth : player.getHealth();
        float health = restoredHealth(target, player.getHealth(), player.getMaxHealth(), player.isEntityAlive());
        if (health > player.getHealth()) {
            player.setHealth(health);
        }
    }

    private static boolean raisesMaxHealth(EntityPlayer player) {
        for (AttributeModifier modifier : player.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getModifiers()) {
            if (MODIFIER_NAME.equals(modifier.getName()) && modifier.getAmount() > 0) {
                return true;
            }
        }
        return false;
    }

    /** The health to set: never lower than now, never above max, and never for a dead player. */
    static float restoredHealth(float target, float current, float max, boolean alive) {
        if (!alive || target <= current) {
            return current;
        }
        return Math.min(target, max);
    }
}
