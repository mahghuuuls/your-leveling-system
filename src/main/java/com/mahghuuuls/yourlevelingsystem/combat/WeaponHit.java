package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;

/** One weapon use by a player: the effective rule, the build it was checked against, and the result. */
final class WeaponHit {

    private final WeaponRule rule;
    private final Allocation applied;
    private final HitScaling scaling;

    WeaponHit(WeaponRule rule, Allocation applied, HitScaling scaling) {
        this.rule = rule;
        this.applied = applied;
        this.scaling = scaling;
    }

    WeaponRule rule() {
        return rule;
    }

    HitScaling scaling() {
        return scaling;
    }

    /** True when the use is worth recording: the damage changes or a requirement is missed. */
    boolean matters() {
        return scaling.changesDamage() || scaling.penalized();
    }

    /** {@code none}, {@code met} or {@code missed(attribute have<need, ...)}, for the debug view. */
    String requirementText() {
        if (rule.requirements().isEmpty()) {
            return "none";
        }
        return scaling.penalized() ? "missed(" + rule.missedRequirements(applied) + ")" : "met";
    }
}
