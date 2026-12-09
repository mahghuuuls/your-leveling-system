package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import net.minecraft.client.resources.I18n;

import java.util.Locale;

/** The text under a stat's value that says what the number is, shared by the altar and the sheet. */
final class StatLabels {

    private StatLabels() {
    }

    /**
     * The label, or null when the number is the stat's exact total and needs none.
     *
     * @param mode      the preview mode's name
     * @param fallback  true when the stat's reading failed and the number is this mod's contribution
     * @param valueName a translation key the client knows, or plain text from another mod; empty for none
     */
    static String of(String mode, boolean fallback, String valueName) {
        String label;
        if (fallback) {
            label = I18n.format("gui.yourlevelingsystem.altar.preview.fallback");
        } else if (PreviewMode.EXACT_TOTAL.name().equals(mode)) {
            label = null;
        } else {
            label = I18n.format("gui.yourlevelingsystem.altar.preview.mode." + mode.toLowerCase(Locale.ROOT));
        }
        if (valueName.isEmpty()) {
            return label == null ? null : Character.toUpperCase(label.charAt(0)) + label.substring(1);
        }
        // A value name is a translation key when this client knows it, else plain text from another mod.
        String value = I18n.hasKey(valueName) ? I18n.format(valueName) : valueName;
        return label == null ? value : I18n.format("gui.yourlevelingsystem.altar.preview.named", value, label);
    }
}
