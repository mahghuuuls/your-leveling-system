package com.mahghuuuls.yourlevelingsystem.api.stat;

/**
 * Thrown by a {@link Stat} that cannot work at all for this player, for example because the player has
 * no attribute it changes. From {@link Stat#preview} the altar shows this mod's contribution only, with
 * no warning of its own; from {@link Stat#apply} the stat is turned off with one warning, as for any
 * other failure.
 */
public class StatUnavailableException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public StatUnavailableException(String message) {
        super(message);
    }
}
