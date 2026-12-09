package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import java.util.EnumMap;
import java.util.Map;

/**
 * Critworks' formula for a weapon's final crit chance and damage multiplier, as its API
 * documentation and {@code CritFormula} give it, and the replacement of this mod's bonuses by the
 * staged ones. Plain Java: no Critworks class is named here, so it can be tested without Critworks.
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

    /**
     * The bonus totals with this mod's share replaced: Critworks already counts this mod's modifiers,
     * so each total loses what this mod sets now and gains the staged amount.
     *
     * @param counted  the totals Critworks counted for the weapon, per bonus; a missing bonus is 0
     * @param oursNow  this mod's modifier amounts now, per bonus
     * @param proposed this mod's staged totals, per bonus
     */
    public static EnumMap<CritBonus, Double> replaced(Map<CritBonus, Double> counted, Map<CritBonus, Double> oursNow,
            Map<CritBonus, Double> proposed) {
        EnumMap<CritBonus, Double> totals = new EnumMap<CritBonus, Double>(CritBonus.class);
        for (CritBonus bonus : CritBonus.values()) {
            totals.put(bonus, amount(counted, bonus) - amount(oursNow, bonus) + amount(proposed, bonus));
        }
        return totals;
    }

    /** The final value a bonus stat shows: the crit chance for a chance bonus, else the damage multiplier. */
    public static double finalValue(CritBonus own, double baseChance, double baseDamage, double damageCap,
            Map<CritBonus, Double> totals) {
        if (own.chance()) {
            return chance(baseChance, amount(totals, CritBonus.INCREASED_CHANCE), amount(totals, CritBonus.ADDITIONAL_CHANCE));
        }
        return multiplier(baseDamage, amount(totals, CritBonus.INCREASED_DAMAGE), amount(totals, CritBonus.ADDITIONAL_DAMAGE), damageCap);
    }

    private static double amount(Map<CritBonus, Double> amounts, CritBonus bonus) {
        Double amount = amounts.get(bonus);
        return amount == null ? 0 : amount;
    }
}
