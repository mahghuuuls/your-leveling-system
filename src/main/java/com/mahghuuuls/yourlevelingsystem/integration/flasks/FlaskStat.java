package com.mahghuuuls.yourlevelingsystem.integration.flasks;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.Collections;

/**
 * One Everfilling Flasks stat: this mod's operation 0 modifier on the flask attribute, with the
 * stat total changed to the attribute's unit. The preview is the attribute's value, a percentage
 * stat as its percent change from base, max charges as Flasks rounds it.
 */
public final class FlaskStat implements Stat {

    /** The value name under a percentage stat's preview. */
    static final String PERCENT_VALUE_NAME = "gui.yourlevelingsystem.altar.preview.value.percent_change";

    private final FlaskStats.Spec spec;
    private final Stat attribute;

    /**
     * @param attribute the attribute stat of {@code spec}, with its ID and name: it sets this mod's
     *                  modifier to an amount in the attribute's unit and previews the attribute's value
     */
    public FlaskStat(FlaskStats.Spec spec, Stat attribute) {
        this.spec = spec;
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
        attribute.apply(player, FlaskStats.amount(spec, total));
    }

    @Override
    public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        return shown(spec, attribute.preview(player, amounts(totals)));
    }

    /** The totals in the attribute's unit, for the attribute stat's preview. */
    PreviewTotals amounts(PreviewTotals totals) {
        return PreviewTotals.of(spec.id(),
                Collections.singletonMap(spec.id(), FlaskStats.amount(spec, totals.currentTotal())),
                Collections.singletonMap(spec.id(), FlaskStats.amount(spec, totals.proposedTotal())));
    }

    /** The attribute values as the player reads them. */
    static StatPreview shown(FlaskStats.Spec spec, StatPreview value) {
        if (spec.whole()) {
            return StatPreview.of(PreviewMode.EXACT_TOTAL, Math.round(value.live()), Math.round(value.proposed()));
        }
        return StatPreview.of(PreviewMode.EXACT_TOTAL, FlaskStats.percentChange(value.live()),
                FlaskStats.percentChange(value.proposed())).withValueName(PERCENT_VALUE_NAME);
    }
}
