package com.mahghuuuls.yourlevelingsystem.combat;

/**
 * The bonus of the release in progress, kept from the moment a player stops using a weapon until
 * the projectiles of that release enter the world.
 *
 * <p>The release is tied to the exact stack object the player stopped using and to the world tick.
 * Minecraft keeps that object as the player's active stack while the weapon fires, even when the
 * last throw empties it, and clears the active stack right after. So a projectile matches only
 * when it enters the world from inside that release: a dispenser, a mob, another player or a later
 * tick never matches. It holds no game type, so tests can use any object as the stack.
 */
final class ReleaseRecord {

    private Object stack;
    private long tick;
    private double percent;
    private String player = "";
    private String item = "";
    private String rule = "";

    /** Starts a release of {@code stack} at {@code tick}. A null stack clears the record. */
    void start(Object stack, long tick, double percent, String player, String item, String rule) {
        this.stack = stack;
        this.tick = tick;
        this.percent = percent;
        this.player = player;
        this.item = item;
        this.rule = rule;
    }

    /** Forgets the release, so it holds no stack after its tick. */
    void clear() {
        stack = null;
    }

    /**
     * True when a projectile whose shooter has {@code activeStack} as its active stack enters the
     * world at {@code tick} from inside this release. The stack must be the same object, not an
     * equal one. A record from an earlier tick is cleared.
     */
    boolean matches(Object activeStack, long tick) {
        if (stack == null) {
            return false;
        }
        if (tick != this.tick) {
            clear();
            return false;
        }
        return activeStack == stack;
    }

    double percent() {
        return percent;
    }

    String player() {
        return player;
    }

    String item() {
        return item;
    }

    String rule() {
        return rule;
    }
}
