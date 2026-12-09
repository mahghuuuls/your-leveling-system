package com.mahghuuuls.yourlevelingsystem.integration.critworks;

/**
 * Critworks' formula for a weapon's final crit chance and damage multiplier, as its API
 * documentation and {@code CritFormula} give it, so the altar can predict them with this mod's bonus
 * replaced. Plain Java: no Critworks class is named here, so it can be tested without Critworks.
 */
public final class CritPreview {

    private CritPreview() {
    }

    /** {@code clamp(base * (1 + increased / 100) + additional, 0, 100)}, in percent. */
    public static double chance(double baseChance, double increased, double additional) {
        return Math.max(0, Math.min(100, baseChance * (1 + increased / 100.0) + additional));
    }

    /** {@code min(cap, max(1, 1 + (base - 1) * (1 + increased / 100) + additional))}. */
    public static double multiplier(double baseMultiplier, double increased, double additional, double cap) {
        return Math.min(cap, Math.max(1, 1 + (baseMultiplier - 1) * (1 + increased / 100.0) + additional));
    }
}
