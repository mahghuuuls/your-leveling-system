package com.mahghuuuls.yourlevelingsystem.core.progression;

/** A pool's position on the XP curve, derived from its total XP. */
public final class LevelProgress {

    private final long totalXp;
    private final int level;
    private final boolean atCap;
    private final long xpIntoLevel;
    private final long xpForNextLevel;
    private final int budget;

    LevelProgress(long totalXp, int level, boolean atCap, long xpIntoLevel, long xpForNextLevel, int budget) {
        this.totalXp = totalXp;
        this.level = level;
        this.atCap = atCap;
        this.xpIntoLevel = xpIntoLevel;
        this.xpForNextLevel = xpForNextLevel;
        this.budget = budget;
    }

    public long totalXp() {
        return totalXp;
    }

    public int level() {
        return level;
    }

    /** True at the max level. XP above the cap is kept and shows in {@link #xpIntoLevel()}. */
    public boolean atCap() {
        return atCap;
    }

    /** XP gained since reaching the current level. At the cap this is the XP kept above it. */
    public long xpIntoLevel() {
        return xpIntoLevel;
    }

    /** XP from the current level to the next one; 0 at the cap. */
    public long xpForNextLevel() {
        return xpForNextLevel;
    }

    public int budget() {
        return budget;
    }
}
