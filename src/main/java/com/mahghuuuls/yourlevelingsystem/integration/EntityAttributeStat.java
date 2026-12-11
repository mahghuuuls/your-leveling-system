package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatUnavailableException;
import net.minecraft.entity.SharedMonsterAttributes;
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
 * Its preview is the attribute's value; a provider package wraps it when its mod reads the value another way.
 */
public final class EntityAttributeStat implements Stat {

    /** The name of every modifier this mod adds; {@code HealthCarry} looks for it on max health. */
    public static final String MODIFIER_NAME = "Your Leveling System";

    private final String id;
    private final String displayName;
    private final String attributeName;
    private final UUID modifierId;

    public EntityAttributeStat(String id, String displayName, String attributeName) {
        this.id = id;
        this.displayName = displayName;
        this.attributeName = attributeName;
        this.modifierId = modifierId(id);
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
        // As vanilla does when the health boost effect ends: a lower max health cuts the health.
        if (attributeName.equalsIgnoreCase(SharedMonsterAttributes.MAX_HEALTH.getName()) && player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** {@link #apply} on an attribute map, so it can be checked without a player. */
    void applyTo(AbstractAttributeMap attributes, double total) {
        IAttributeInstance attribute = attributes.getAttributeInstanceByName(attributeName);
        if (attribute == null) {
            if (total == 0) {
                return;
            }
            throw new StatUnavailableException("the player has no attribute " + attributeName);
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
     * @throws StatUnavailableException when the player has no such attribute: the altar falls back to
     *         the contribution only, and {@link #apply} gives the one warning
     */
    StatPreview previewOn(AbstractAttributeMap attributes, double proposed) {
        IAttributeInstance attribute = attributes.getAttributeInstanceByName(attributeName);
        if (attribute == null) {
            throw new StatUnavailableException("the player has no attribute " + attributeName);
        }
        return StatPreview.of(PreviewMode.EXACT_TOTAL, read(attribute, false, 0), read(attribute, true, proposed));
    }

    /**
     * Minecraft's attribute value (base and operation 0, then operation 1, then operation 2, clamped),
     * with this mod's modifier replaced when {@code replace}. The attributes this mod maps have no
     * parent attribute, so only the instance's own modifiers count.
     */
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
        double value = base;
        for (AttributeModifier modifier : attribute.getModifiersByOperation(1)) {
            value += base * modifier.getAmount();
        }
        for (AttributeModifier modifier : attribute.getModifiersByOperation(2)) {
            value *= 1 + modifier.getAmount();
        }
        return attribute.getAttribute().clampValue(value);
    }
}
