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

    /** The translation key for {@code unspent} points. */
    static String key(int unspent) {
        return unspent == 1 ? ONE : MANY;
    }
}
