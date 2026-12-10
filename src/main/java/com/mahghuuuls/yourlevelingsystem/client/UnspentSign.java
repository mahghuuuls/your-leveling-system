package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;

/** When the unspent points sign shows, and its text key. Plain logic, so it is unit-tested. */
final class UnspentSign {

    static final String ONE = "hud.yourlevelingsystem.unspent.one";
    static final String MANY = "hud.yourlevelingsystem.unspent.many";

    private UnspentSign() {
    }

    /** True when the setting is on and the last player state has at least one unspent point. */
    static boolean shows(boolean enabled, PlayerStateMessage state) {
        return enabled && state != null && state.unspent() > 0;
    }

    /** Space between the sign and a boss bar, in GUI pixels. */
    static final int GAP = 2;

    /**
     * The sign's top edge: {@code margin} from the screen's top, or below the boss bars drawn this
     * frame when the sign would reach their left edge. {@code bossBottom} is 0 when no boss bar is drawn.
     */
    static int top(int margin, int signRight, int bossLeft, int bossBottom) {
        return bossBottom > 0 && signRight + GAP > bossLeft ? bossBottom + GAP : margin;
    }

    /**
     * The left edge a boss bar takes this frame: the bar itself, or its name centered above the
     * 182-pixel bar when the name is wider.
     */
    static int bossLeft(int barX, int screenWidth, int nameWidth) {
        return Math.min(barX, screenWidth / 2 - nameWidth / 2);
    }

    /** The translation key for {@code unspent} points. */
    static String key(int unspent) {
        return unspent == 1 ? ONE : MANY;
    }
}
