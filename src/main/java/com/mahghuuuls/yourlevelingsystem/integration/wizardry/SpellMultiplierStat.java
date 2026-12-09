package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * A WizardryUtils spell stat. Spells use {@code 0.01 * attribute value}, so the preview shows the
 * attribute as that multiplier (a base of 100 is 1.0), not a final spell value.
 */
final class SpellMultiplierStat implements Stat {

    private final Stat attribute;

    /** @param attribute the attribute stat: it sets this mod's modifier and previews the attribute's value */
    SpellMultiplierStat(Stat attribute) {
        this.attribute = attribute;
    }

    @Override
    public String id() {
        return attribute.id();
    }

    @Override
    public String displayName() {
        return attribute.displayName();
    }

    @Override
    public StatKind kind() {
        return StatKind.SPENDABLE;
    }

    @Override
    public void apply(EntityPlayerMP player, double total) {
        attribute.apply(player, total);
    }

    @Override
    public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        return multiplier(attribute.preview(player, totals));
    }

    /** The attribute value preview as the multiplier spells use. */
    static StatPreview multiplier(StatPreview value) {
        return StatPreview.of(PreviewMode.ATTRIBUTE_MULTIPLIER, value.live() / 100.0, value.proposed() / 100.0);
    }
}
