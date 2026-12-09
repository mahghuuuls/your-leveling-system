package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.ai.attributes.RangedAttribute;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The generic attribute stat on a real vanilla attribute map, as a player has one. */
class EntityAttributeStatTest {

    private static final UUID OTHER = new UUID(5555L, 6666L);

    private final AbstractAttributeMap map = new AttributeMap();
    private final IAttributeInstance potency = map.registerAttribute(
            new RangedAttribute(null, "test.SpellPotency", 100, 0, 10000));
    private final EntityAttributeStat stat = new EntityAttributeStat("test:spell_potency", "Spell Potency", "test.SpellPotency");

    @Test
    void setsOneOwnModifierToTheWholeTotalAndLeavesOtherSourcesAlone() {
        potency.applyModifier(new AttributeModifier(OTHER, "other", 10, 0));
        stat.applyTo(map, 3);
        stat.applyTo(map, 3);
        assertEquals(113, potency.getAttributeValue(), 1e-9);
        assertEquals(2, potency.getModifiers().size());
        stat.applyTo(map, 5);
        assertEquals(115, potency.getAttributeValue(), 1e-9);
        AttributeModifier own = potency.getModifier(EntityAttributeStat.modifierId("test:spell_potency"));
        assertEquals(5, own.getAmount(), 1e-9);
        assertEquals(0, own.getOperation());
    }

    @Test
    void zeroRemovesOnlyTheOwnModifier() {
        potency.applyModifier(new AttributeModifier(OTHER, "other", 10, 0));
        stat.applyTo(map, 4);
        stat.applyTo(map, 0);
        assertNull(potency.getModifier(EntityAttributeStat.modifierId("test:spell_potency")));
        assertEquals(110, potency.getAttributeValue(), 1e-9);
    }

    @Test
    void aMissingAttributeFailsOnlyWhenThereIsSomethingToSet() {
        EntityAttributeStat missing = new EntityAttributeStat("test:spell_haste", "Spell Haste", "test.SpellHaste");
        assertDoesNotThrow(() -> missing.applyTo(map, 0));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> missing.applyTo(map, 1));
        assertEquals("the player has no attribute test.SpellHaste", e.getMessage());
    }

    @Test
    void theModifierIdIsFixedPerStat() {
        assertEquals(EntityAttributeStat.modifierId("a:b"), EntityAttributeStat.modifierId("a:b"));
        assertEquals(false, EntityAttributeStat.modifierId("a:b").equals(EntityAttributeStat.modifierId("a:c")));
    }

    @Test
    void previewGivesTheValueNowAndWithTheOwnModifierReplacedAndChangesNothing() {
        potency.applyModifier(new AttributeModifier(OTHER, "other", 10, 0));
        potency.applyModifier(new AttributeModifier(new UUID(1L, 2L), "half more", 0.5, 1));
        stat.applyTo(map, 4);
        StatPreview preview = stat.previewOn(map, 6);
        assertEquals(PreviewMode.EXACT_TOTAL, preview.mode());
        assertEquals(114 * 1.5, preview.live(), 1e-9);
        assertEquals(116 * 1.5, preview.proposed(), 1e-9);
        assertEquals(114 * 1.5, potency.getAttributeValue(), 1e-9);
        assertEquals(4, potency.getModifier(EntityAttributeStat.modifierId("test:spell_potency")).getAmount(), 1e-9);
    }

    @Test
    void aPercentMultiplierPreviewDividesByHundred() {
        EntityAttributeStat multiplier = new EntityAttributeStat("test:spell_potency", "Spell Potency", "test.SpellPotency",
                EntityAttributeStat.Reading.PERCENT_MULTIPLIER);
        StatPreview preview = multiplier.previewOn(map, 25);
        assertEquals(PreviewMode.ATTRIBUTE_MULTIPLIER, preview.mode());
        assertEquals(1.0, preview.live(), 1e-9);
        assertEquals(1.25, preview.proposed(), 1e-9);
    }

    @Test
    void anOperationZeroSumIgnoresOtherOperationsAndTheClamp() {
        IAttributeInstance haste = map.registerAttribute(new RangedAttribute(null, "test.SpellHaste", 0, -100, 100));
        haste.applyModifier(new AttributeModifier(OTHER, "other", 5, 0));
        haste.applyModifier(new AttributeModifier(new UUID(1L, 2L), "double", 1, 1));
        EntityAttributeStat stat = new EntityAttributeStat("test:spell_haste", "Spell Haste", "test.SpellHaste",
                EntityAttributeStat.Reading.OPERATION_ZERO_SUM);
        StatPreview preview = stat.previewOn(map, 200);
        assertEquals(PreviewMode.EXACT_TOTAL, preview.mode());
        assertEquals(5, preview.live(), 1e-9);
        assertEquals(205, preview.proposed(), 1e-9);
    }

    @Test
    void previewOfAMissingAttributeFails() {
        EntityAttributeStat missing = new EntityAttributeStat("test:none", "None", "test.None");
        assertThrows(IllegalStateException.class, () -> missing.previewOn(map, 1));
    }
}
