package com.mahghuuuls.yourlevelingsystem.core.stat;

import java.util.regex.Pattern;

/** The form of a stat ID: {@code provider:stat}, each part lower case letters, digits or _. */
public final class StatIds {

    private static final Pattern FORM = Pattern.compile("[a-z0-9_]+:[a-z0-9_]+");

    private StatIds() {
    }

    public static boolean isValid(String id) {
        return id != null && FORM.matcher(id).matches();
    }

    /** The part before the colon of a valid ID. */
    public static String provider(String id) {
        return id.substring(0, id.indexOf(':'));
    }
}
