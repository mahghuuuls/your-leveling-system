package com.mahghuuuls.yourlevelingsystem.combat;

import net.minecraft.nbt.NBTTagCompound;

/**
 * The weapon effect a projectile carries from its release: the damage multiplier (the bonus, or the
 * requirement penalty), the bonus percent, whether it is a penalty, and for the debug view the
 * player, the launching item and the rule. It is taken once, when the projectile enters the world,
 * and saved with the projectile, so a reload keeps it and never takes it again.
 */
public final class ProjectileSnapshot {

    private static final String BONUS = "Bonus";
    private static final String MULTIPLIER = "Multiplier";
    private static final String PENALTY = "Penalty";
    private static final String PLAYER = "Player";
    private static final String ITEM = "Item";
    private static final String RULE = "Rule";

    private boolean captured;
    private double percent;
    private double multiplier = 1.0;
    private boolean penalized;
    private String player = "";
    private String item = "";
    private String rule = "";

    /**
     * Stores the release bonus. Returns false, and changes nothing, when this projectile already
     * has one: a projectile keeps the bonus of its first release.
     */
    public boolean capture(double percent, double multiplier, boolean penalized, String player, String item, String rule) {
        if (captured) {
            return false;
        }
        this.captured = true;
        this.percent = percent;
        this.multiplier = multiplier;
        this.penalized = penalized;
        this.player = player;
        this.item = item;
        this.rule = rule;
        return true;
    }

    public boolean captured() {
        return captured;
    }

    /** Damage bonus in percent; 0 when nothing was captured or when it is a penalty. */
    public double percent() {
        return percent;
    }

    /** The factor a hit's damage is multiplied by; 1 when nothing was captured. */
    public double multiplier() {
        return multiplier;
    }

    /** True when the player missed a requirement of the weapon at release. */
    public boolean penalized() {
        return penalized;
    }

    public String player() {
        return player;
    }

    public String item() {
        return item;
    }

    public String rule() {
        return rule;
    }

    /** An empty tag when nothing was captured: a projectile without a bonus saves no bonus values. */
    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (captured) {
            tag.setDouble(BONUS, percent);
            tag.setDouble(MULTIPLIER, multiplier);
            tag.setBoolean(PENALTY, penalized);
            tag.setString(PLAYER, player);
            tag.setString(ITEM, item);
            tag.setString(RULE, rule);
        }
        return tag;
    }

    /**
     * Reads a saved snapshot. A tag without a finite, non-negative bonus leaves the projectile
     * without a bonus.
     */
    public void read(NBTTagCompound tag) {
        if (captured || !tag.hasKey(BONUS, 6)) {
            return;
        }
        double saved = tag.getDouble(BONUS);
        if (!finiteAtLeastZero(saved)) {
            return;
        }
        // A projectile saved before requirements existed has only its bonus.
        double savedMultiplier = tag.hasKey(MULTIPLIER, 6) ? tag.getDouble(MULTIPLIER) : 1 + saved / 100;
        if (!finiteAtLeastZero(savedMultiplier)) {
            return;
        }
        capture(saved, savedMultiplier, tag.getBoolean(PENALTY), tag.getString(PLAYER), tag.getString(ITEM), tag.getString(RULE));
    }

    private static boolean finiteAtLeastZero(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value) && value >= 0;
    }
}
