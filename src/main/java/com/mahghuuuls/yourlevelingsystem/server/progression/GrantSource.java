package com.mahghuuuls.yourlevelingsystem.server.progression;

/** What asked for a grant. It only labels the debug view line; every source follows the same rules. */
public enum GrantSource {
    COMMAND("command"),
    API("api"),
    VANILLA("vanilla");

    private final String label;

    GrantSource(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
