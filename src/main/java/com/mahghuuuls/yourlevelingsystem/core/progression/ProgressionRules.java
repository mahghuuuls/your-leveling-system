package com.mahghuuuls.yourlevelingsystem.core.progression;

import java.util.Arrays;

/**
 * The XP curve, the level cap and the point budget of one server session.
 *
 * <p>Level and budget are never stored anywhere: they are derived from a pool's total XP with
 * these rules, so XP kept above the cap counts toward new levels when the cap is raised, and a
 * reconnect or restart can never grant points twice.
 */
public final class ProgressionRules {

    /** Index {@code L - 1} holds the total XP needed to reach level {@code L}. */
    private final long[] totalXpToReach;
    private final int startingPoints;
    private final int pointsPerLevel;

    private ProgressionRules(long[] totalXpToReach, int startingPoints, int pointsPerLevel) {
        if (startingPoints < 0 || pointsPerLevel < 0) {
            throw new IllegalArgumentException("Point values must not be negative");
        }
        this.totalXpToReach = totalXpToReach;
        this.startingPoints = startingPoints;
        this.pointsPerLevel = pointsPerLevel;
    }

    /**
     * XP from level L to L + 1 is {@code base + growth x (L - 1) ^ power}, rounded to a whole number.
     */
    public static ProgressionRules formula(long base, long growth, double power, int maxLevel,
                                           int startingPoints, int pointsPerLevel) {
        if (base < 1 || growth < 0 || !(power >= 0) || Double.isInfinite(power)) {
            throw new IllegalArgumentException("Invalid XP curve: base " + base + ", growth " + growth + ", power " + power);
        }
        checkMaxLevel(maxLevel);
        long[] steps = new long[maxLevel - 1];
        for (int level = 1; level < maxLevel; level++) {
            // Math.round saturates at Long.MAX_VALUE for very steep curves.
            steps[level - 1] = Math.round(base + growth * Math.pow(level - 1, power));
        }
        return new ProgressionRules(cumulative(steps), startingPoints, pointsPerLevel);
    }

    /**
     * Entry {@code i} is the XP needed from level {@code i + 1} to level {@code i + 2}. A list shorter
     * than {@code maxLevel - 1} entries makes its last covered level the cap.
     */
    public static ProgressionRules explicit(long[] xpPerLevel, int maxLevel, int startingPoints, int pointsPerLevel) {
        checkMaxLevel(maxLevel);
        if (xpPerLevel.length == 0) {
            throw new IllegalArgumentException("An explicit XP list needs at least one entry");
        }
        for (long step : xpPerLevel) {
            if (step < 1) {
                throw new IllegalArgumentException("Every explicit XP entry must be at least 1, found " + step);
            }
        }
        int reachableMax = Math.min(maxLevel, xpPerLevel.length + 1);
        return new ProgressionRules(cumulative(Arrays.copyOf(xpPerLevel, reachableMax - 1)), startingPoints, pointsPerLevel);
    }

    private static void checkMaxLevel(int maxLevel) {
        if (maxLevel < 1) {
            throw new IllegalArgumentException("The max level must be at least 1, found " + maxLevel);
        }
    }

    private static long[] cumulative(long[] steps) {
        long[] totals = new long[steps.length + 1];
        for (int i = 0; i < steps.length; i++) {
            long next = totals[i] + steps[i];
            totals[i + 1] = next < totals[i] ? Long.MAX_VALUE : next;
        }
        return totals;
    }

    /** The highest level a pool can reach with these rules. */
    public int maxLevel() {
        return totalXpToReach.length;
    }

    /** Total XP needed to reach {@code level}, for levels 1 to {@link #maxLevel()}. */
    public long totalXpToReach(int level) {
        if (level < 1 || level > maxLevel()) {
            throw new IllegalArgumentException("Level out of range: " + level);
        }
        return totalXpToReach[level - 1];
    }

    /** Point budget at {@code level}: starting points plus points per level for each level above 1. */
    public int budgetAt(int level) {
        return startingPoints + pointsPerLevel * (level - 1);
    }

    /** Level, progress and budget of a pool holding {@code totalXp}. */
    public LevelProgress progress(long totalXp) {
        long xp = Math.max(0, totalXp);
        int level = 1;
        while (level < maxLevel() && totalXpToReach[level] <= xp) {
            level++;
        }
        boolean atCap = level == maxLevel();
        long xpIntoLevel = xp - totalXpToReach[level - 1];
        long xpForNextLevel = atCap ? 0 : totalXpToReach[level] - totalXpToReach[level - 1];
        return new LevelProgress(xp, level, atCap, xpIntoLevel, xpForNextLevel, budgetAt(level));
    }
}
