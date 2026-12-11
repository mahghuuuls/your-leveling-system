package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the combat handlers record about one weapon use. */
class WeaponHitTest {

    private static final WeaponRule BOW = new WeaponRule("minecraft:bow", Collections.singletonMap("dexterity", 1.0),
            Collections.singletonMap("dexterity", 5));
    private static final Allocation NONE = Allocation.of(Collections.<String, Integer>emptyMap());

    @Test
    void aMissedRequirementMattersEvenWhenThePenaltyLeavesTheDamage() {
        WeaponHit hit = new WeaponHit(BOW, NONE, HitScaling.penalty(1.0));
        assertFalse(hit.scaling().changesDamage());
        assertTrue(hit.matters(), "a penalty of 1 must still be recorded at release");
        assertEquals("missed(dexterity 0<5)", hit.requirementText());
    }

    @Test
    void aRuleWithoutBonusOrRequirementDoesNotMatter() {
        WeaponRule plain = new WeaponRule("minecraft:bow", Collections.singletonMap("dexterity", 1.0));
        WeaponHit hit = new WeaponHit(plain, NONE, HitScaling.bonus(0));
        assertFalse(hit.matters());
        assertEquals("none", hit.requirementText());
    }

    @Test
    void aMetRequirementSaysMet() {
        WeaponHit hit = new WeaponHit(BOW, Allocation.of(Collections.singletonMap("dexterity", 5)), HitScaling.bonus(10));
        assertEquals("met", hit.requirementText());
        assertTrue(hit.matters());
    }
}
