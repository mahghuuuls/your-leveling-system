package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A stat that is a player attribute another mod registers, changed through one operation 0
 * modifier that belongs to this mod alone. Other modifiers on the attribute are never touched. The
 * modifier is not saved with the player: every login, respawn and dimension change sets it again.
 */
public final class EntityAttributeStat implements Stat {

    private static final String MODIFIER_NAME = "Your Leveling System";

    private final String id;
    private final String displayName;
    private final String attributeName;
    private final UUID modifierId;
    private final Reading reading;

    /** How the altar preview reads the attribute: what the mod that owns it counts. */
    public enum Reading {
        /** Minecraft's attribute value: base, then each operation in turn, clamped. */
        VALUE,
        /** Minecraft's attribute value divided by 100, as a multiplier (a base of 100 is 1.0). */
        PERCENT_MULTIPLIER,
        /** The base plus the operation 0 modifiers only, for a mod that ignores operations 1 and 2. */
        OPERATION_ZERO_SUM
    }

    public EntityAttributeStat(String id, String displayName, String attributeName) {
        this(id, displayName, attributeName, Reading.VALUE);
    }

    public EntityAttributeStat(String id, String displayName, String attributeName, Reading reading) {
        this.id = id;
        this.displayName = displayName;
        this.attributeName = attributeName;
        this.modifierId = modifierId(id);
        this.reading = reading;
    }

    /** The modifier UUID of a stat: fixed per stat ID, so it is the same in every session. */
    public static UUID modifierId(String statId) {
        return UUID.nameUUIDFromBytes(("yourlevelingsystem:" + statId).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String displayName() {
        return displayName;
    }

    @Override
    public StatKind kind() {
        return StatKind.SPENDABLE;
    }

    public String attributeName() {
        return attributeName;
    }

    /**
     * @throws IllegalStateException when the player has no such attribute and {@code total} is not 0
     */
    @Override
    public void apply(EntityPlayerMP player, double total) {
        applyTo(player.getAttributeMap(), total);
    }

    /** {@link #apply} on an attribute map, so it can be checked without a player. */
    void applyTo(AbstractAttributeMap attributes, double total) {
        IAttributeInstance attribute = attributes.getAttributeInstanceByName(attributeName);
        if (attribute == null) {
            if (total == 0) {
                return;
            }
            throw new IllegalStateException("the player has no attribute " + attributeName);
        }
        AttributeModifier current = attribute.getModifier(modifierId);
        if (current != null) {
            if (current.getAmount() == total && current.getOperation() == 0) {
                return;
            }
            attribute.removeModifier(current);
        }
        if (total != 0) {
            attribute.applyModifier(new AttributeModifier(modifierId, MODIFIER_NAME, total, 0).setSaved(false));
        }
    }

    @Override
    public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        return previewOn(player.getAttributeMap(), totals.proposedTotal());
    }

    /**
     * {@link #preview} on an attribute map: the attribute as it is and with this mod's modifier set
     * to {@code proposed}. It changes nothing.
     *
     * @throws IllegalStateException when the player has no such attribute
     */
    StatPreview previewOn(AbstractAttributeMap attributes, double proposed) {
        IAttributeInstance attribute = attributes.getAttributeInstanceByName(attributeName);
        if (attribute == null) {
            throw new IllegalStateException("the player has no attribute " + attributeName);
        }
        double live = read(attribute, false, 0);
        double next = read(attribute, true, proposed);
        PreviewMode mode = reading == Reading.PERCENT_MULTIPLIER ? PreviewMode.ATTRIBUTE_MULTIPLIER : PreviewMode.EXACT_TOTAL;
        return StatPreview.of(mode, live, next);
    }

    /** The attribute's value as {@link #reading} counts it, with this mod's modifier replaced when {@code replace}. */
    private double read(IAttributeInstance attribute, boolean replace, double replacement) {
        double base = attribute.getBaseValue();
        for (AttributeModifier modifier : attribute.getModifiersByOperation(0)) {
            if (!(replace && modifier.getID().equals(modifierId))) {
                base += modifier.getAmount();
            }
        }
        if (replace) {
            base += replacement;
        }
        if (reading == Reading.OPERATION_ZERO_SUM) {
            return base;
        }
        double value = base;
        for (AttributeModifier modifier : attribute.getModifiersByOperation(1)) {
            value += base * modifier.getAmount();
        }
        for (AttributeModifier modifier : attribute.getModifiersByOperation(2)) {
            value *= 1 + modifier.getAmount();
        }
        value = attribute.getAttribute().clampValue(value);
        return reading == Reading.PERCENT_MULTIPLIER ? value / 100.0 : value;
    }
}
