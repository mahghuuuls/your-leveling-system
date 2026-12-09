package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;

/** One affected stat in the altar's preview. Immutable. */
public final class PreviewLine {

    private final String statId;
    private final String displayName;
    private final StatPreview preview;
    private final boolean higherIsBetter;
    private final boolean fallback;

    PreviewLine(String statId, String displayName, StatPreview preview, boolean higherIsBetter, boolean fallback) {
        this.statId = statId;
        this.displayName = displayName;
        this.preview = preview;
        this.higherIsBetter = higherIsBetter;
        this.fallback = fallback;
    }

    public String statId() {
        return statId;
    }

    public String displayName() {
        return displayName;
    }

    public StatPreview preview() {
        return preview;
    }

    public boolean higherIsBetter() {
        return higherIsBetter;
    }

    /** True when the stat's own preview failed and this is the contribution only. */
    public boolean fallback() {
        return fallback;
    }
}
