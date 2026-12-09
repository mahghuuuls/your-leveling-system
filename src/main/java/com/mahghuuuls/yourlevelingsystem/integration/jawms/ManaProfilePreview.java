package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.jawms.api.ManaApi;
import com.mahghuuuls.jawms.api.ManaContribution;
import com.mahghuuuls.jawms.api.ManaContributionDisposition;
import com.mahghuuuls.jawms.api.ManaContributionExplanation;
import com.mahghuuuls.jawms.api.ManaProfileExplanation;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import electroblob.wizardry.constants.Element;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A JAWMS stat's altar preview: the player's whole value from JAWMS's last accepted profile, and the
 * value with this mod's contribution replaced by the staged one, by JAWMS's arithmetic. Food and
 * every other applied source stay in. It changes nothing: {@code explainManaProfile} only reads.
 */
final class ManaProfilePreview {

    /** The start of JAWMS 1.5.0's message when no profile has been accepted yet ({@code ManaService.explainAcceptedProfile}). */
    static final String MAXIMUM_NAME = "gui.yourlevelingsystem.altar.preview.value.maximum_mana";
    static final String REGENERATION_NAME = "gui.yourlevelingsystem.altar.preview.value.mana_regeneration";
    static final String NO_PROFILE_YET = "No authoritative JAWMS mana-profile evaluation has been accepted yet";

    private ManaProfilePreview() {
    }

    static StatPreview preview(EntityPlayerMP player, int index, PreviewTotals totals) {
        ManaProfileExplanation explanation;
        try {
            explanation = ManaApi.explainManaProfile(player);
        } catch (IllegalStateException e) {
            // No accepted profile yet (just joined): a normal state, so only the contribution is shown.
            // Any other refusal (wrong thread, no mana capability) is a fault: the preview service
            // falls back and warns.
            String message = e.getMessage();
            if (message != null && message.startsWith(NO_PROFILE_YET)) {
                return StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, totals.currentTotal(), totals.proposedTotal());
            }
            throw e;
        }
        List<String> ids = ManaStats.ids();
        double[] proposed = new double[ManaStats.COUNT];
        for (int i = 0; i < ManaStats.COUNT; i++) {
            proposed[i] = totals.proposed(ids.get(i));
        }
        return preview(explanation, index, JawmsIntegration.contribution(proposed));
    }

    static StatPreview preview(ManaProfileExplanation explanation, int index, ManaContribution ours) {
        List<ManaPreview.Source<ManaContribution>> sources = new ArrayList<ManaPreview.Source<ManaContribution>>();
        for (ManaContributionExplanation entry : explanation.getContributions()) {
            boolean own = JawmsIntegration.PROVIDER_ID.equals(entry.getSourceId());
            ManaContributionDisposition disposition = entry.getDisposition();
            boolean counts = disposition == ManaContributionDisposition.APPLIED
                    || own && disposition == ManaContributionDisposition.EMPTY;
            sources.add(new ManaPreview.Source<ManaContribution>(own, counts,
                    entry.hasAcceptedContribution() ? entry.getAcceptedContribution() : null));
        }
        List<ManaContribution> counted = ManaPreview.replaced(sources, ours);
        List<ManaPreview.Terms> maximum = new ArrayList<ManaPreview.Terms>();
        List<ManaPreview.Terms> regeneration = new ArrayList<ManaPreview.Terms>();
        for (ManaContribution contribution : counted) {
            maximum.add(new ManaPreview.Terms(contribution.getFlatMaximumMana(), contribution.getMaximumManaIncrease(),
                    contribution.getMaximumManaReduction()));
            regeneration.add(new ManaPreview.Terms(contribution.getFlatRegeneration(), contribution.getRegenerationIncrease(),
                    contribution.getRegenerationReduction()));
        }
        switch (index) {
            case ManaStats.MAX_MANA:
            case ManaStats.MAX_MANA_PERCENT:
                return named(StatPreview.of(PreviewMode.EXACT_TOTAL, explanation.getFinalMaximumMana(),
                        ManaPreview.maximumMana(ManaPreview.value(explanation.getConfiguredBaseMaximumMana(), maximum))),
                        index == ManaStats.MAX_MANA_PERCENT, MAXIMUM_NAME);
            case ManaStats.REGENERATION:
            case ManaStats.REGENERATION_PERCENT:
                return named(StatPreview.of(PreviewMode.EXACT_TOTAL, explanation.getFinalRegeneration(),
                        ManaPreview.value(explanation.getConfiguredBaseRegeneration(), regeneration)),
                        index == ManaStats.REGENERATION_PERCENT, REGENERATION_NAME);
            case ManaStats.SPELL_EFFICIENCY: {
                double points = 0;
                for (ManaContribution contribution : counted) {
                    points += contribution.getGlobalSpellEfficiency();
                }
                return StatPreview.of(PreviewMode.EXACT_TOTAL, explanation.getGlobalSpellEfficiency(), points);
            }
            default: {
                Element element = Element.valueOf(ManaStats.ELEMENTS.get(index - ManaStats.FIRST_ELEMENT_EFFICIENCY).toUpperCase(Locale.ROOT));
                double points = 0;
                for (ManaContribution contribution : counted) {
                    points += contribution.getElementSpellEfficiency(element);
                }
                Double live = explanation.getElementSpellEfficiency().get(element);
                return StatPreview.of(PreviewMode.EXACT_TOTAL, live == null ? 0 : live, points);
            }
        }
    }

    private static StatPreview named(StatPreview preview, boolean named, String name) {
        return named ? preview.withValueName(name) : preview;
    }
}
