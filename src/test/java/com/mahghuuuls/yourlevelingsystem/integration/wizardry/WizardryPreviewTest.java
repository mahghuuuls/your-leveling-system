package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The WizardryUtils multiplier and the Wizardry Stat Bridge haste time multiplier, on a vanilla attribute map. */
class WizardryPreviewTest {

    private static final Function<String, UUID> IDS = id -> UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
    private static final AttributeStatSpec GENERAL = new AttributeStatSpec("test:spell_haste", "Spell Haste", "test.SpellHaste");
    private static final AttributeStatSpec FIRE = new AttributeStatSpec("test:fire_spell_haste", "Fire Spell Haste", "test.FireSpellHaste");

    private final AbstractAttributeMap map = new AttributeMap();
    private final IAttributeInstance general = map.registerAttribute(new RangedAttribute(null, "test.SpellHaste", 0, -1e9, 1e9));
    private final IAttributeInstance fire = map.registerAttribute(new RangedAttribute(null, "test.FireSpellHaste", 0, -1e9, 1e9));

    @Test
    void aSpellStatValueIsShownAsTheMultiplierSpellsUse() {
        StatPreview preview = SpellMultiplierStat.multiplier(StatPreview.of(PreviewMode.EXACT_TOTAL, 100, 125));
        assertEquals(PreviewMode.ATTRIBUTE_MULTIPLIER, preview.mode());
        assertEquals(1.0, preview.live(), 1e-9);
        assertEquals(1.25, preview.proposed(), 1e-9);
    }

    @Test
    void hasteTimeIsHundredOverHundredPlusPointsAndPointsNeverGoBelowZero() {
        assertEquals(1.0, HasteStat.timeMultiplier(0), 1e-12);
        assertEquals(0.5, HasteStat.timeMultiplier(100), 1e-12);
        assertEquals(100.0 / 125, HasteStat.timeMultiplier(25), 1e-12);
        assertEquals(1.0, HasteStat.timeMultiplier(-40), 1e-12);
    }

    @Test
    void generalHasteReplacesThisModsModifierAndKeepsOtherOperationZeroSources() {
        general.applyModifier(new AttributeModifier(new UUID(1L, 1L), "other", 20, 0));
        general.applyModifier(new AttributeModifier(new UUID(2L, 2L), "ignored by the bridge", 1, 2));
        general.applyModifier(new AttributeModifier(IDS.apply(GENERAL.id()), "ours", 5, 0));
        HasteStat stat = new HasteStat(null, GENERAL, GENERAL, IDS);
        StatPreview preview = stat.previewOn(map, totals(GENERAL.id(), 5, 30));
        assertEquals(PreviewMode.ATTRIBUTE_MULTIPLIER, preview.mode());
        assertEquals(100.0 / 125, preview.live(), 1e-12);
        assertEquals(100.0 / 150, preview.proposed(), 1e-12);
        assertEquals(HasteStat.VALUE_NAME, preview.valueName());
        assertFalse(stat.higherIsBetter());
    }

    @Test
    void elementHasteAddsTheGeneralPointsWithBothStagedTotals() {
        general.applyModifier(new AttributeModifier(IDS.apply(GENERAL.id()), "ours", 10, 0));
        fire.applyModifier(new AttributeModifier(new UUID(3L, 3L), "other", 15, 0));
        Map<String, Double> current = new HashMap<String, Double>();
        current.put(GENERAL.id(), 10.0);
        Map<String, Double> proposed = new HashMap<String, Double>();
        proposed.put(GENERAL.id(), 20.0);
        proposed.put(FIRE.id(), 5.0);
        StatPreview preview = new HasteStat(null, FIRE, GENERAL, IDS).previewOn(map, PreviewTotals.of(FIRE.id(), current, proposed));
        assertEquals(100.0 / 125, preview.live(), 1e-12);
        assertEquals(100.0 / 140, preview.proposed(), 1e-12);
    }

    @Test
    void anAmountThatIsNotFiniteIsSkippedAsTheBridgeDoes() {
        general.applyModifier(new AttributeModifier(new UUID(4L, 4L), "broken", Double.POSITIVE_INFINITY, 0));
        general.applyModifier(new AttributeModifier(new UUID(5L, 5L), "broken too", Double.NaN, 0));
        general.applyModifier(new AttributeModifier(new UUID(6L, 6L), "other", 25, 0));
        StatPreview preview = new HasteStat(null, GENERAL, GENERAL, IDS).previewOn(map, totals(GENERAL.id(), 0, 25));
        assertEquals(100.0 / 125, preview.live(), 1e-12);
        assertEquals(100.0 / 150, preview.proposed(), 1e-12);
    }

    @Test
    void aMissingHasteAttributeFails() {
        AttributeStatSpec none = new AttributeStatSpec("test:none", "None", "test.None");
        assertThrows(IllegalStateException.class, () -> new HasteStat(null, none, none, IDS).previewOn(map, totals(none.id(), 0, 1)));
    }

    private static PreviewTotals totals(String id, double current, double proposed) {
        Map<String, Double> now = new HashMap<String, Double>();
        now.put(id, current);
        Map<String, Double> next = new HashMap<String, Double>();
        next.put(id, proposed);
        return PreviewTotals.of(id, now, next);
    }
}
