package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * One player's presets in the order they were saved. Immutable: each change returns a
 * {@link Change} with the outcome and the new list. Names are unique, ignoring case.
 * Saving, renaming, overwriting or deleting a preset never touches the applied build, and a
 * preset is a copy, so later spending never changes it.
 */
public final class PresetList {

    /** Longest preset name, in characters, after trimming. */
    public static final int NAME_MAX_LENGTH = 32;

    private static final PresetList EMPTY = new PresetList(Collections.<Preset>emptyList());

    private final List<Preset> presets;

    private PresetList(List<Preset> presets) {
        this.presets = presets;
    }

    public static PresetList empty() {
        return EMPTY;
    }

    /** A list as saved; the caller has checked the names. */
    public static PresetList of(List<Preset> presets) {
        return presets.isEmpty() ? EMPTY : new PresetList(Collections.unmodifiableList(new ArrayList<Preset>(presets)));
    }

    /** The outcome of a change and the list after it; the list is unchanged unless the check is OK. */
    public static final class Change {

        private final BuildCheck check;
        private final PresetList list;

        Change(BuildCheck check, PresetList list) {
            this.check = check;
            this.list = list;
        }

        public BuildCheck check() {
            return check;
        }

        public PresetList list() {
            return list;
        }
    }

    public List<Preset> asList() {
        return presets;
    }

    public int size() {
        return presets.size();
    }

    /** The preset with this name, ignoring case and surrounding spaces, or null. */
    public Preset find(String name) {
        int index = indexOf(name);
        return index < 0 ? null : presets.get(index);
    }

    /**
     * The name as stored: trimmed, 1 to {@link #NAME_MAX_LENGTH} characters, no control or
     * formatting characters. Null when the name cannot be used.
     */
    public static String cleanName(String name) {
        if (name == null) {
            return null;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            return null;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isISOControl(c) || c == '§') {
                return null;
            }
        }
        return trimmed;
    }

    /** Saves {@code points} as a new preset, when the name is free and fewer than {@code max} presets exist. */
    public Change save(String name, Allocation points, int max) {
        String clean = cleanName(name);
        if (clean == null) {
            return unchanged(BuildCheck.PRESET_NAME_INVALID);
        }
        if (indexOf(clean) >= 0) {
            return unchanged(BuildCheck.PRESET_NAME_TAKEN);
        }
        if (presets.size() >= max) {
            return unchanged(BuildCheck.PRESET_LIMIT);
        }
        List<Preset> next = new ArrayList<Preset>(presets);
        next.add(new Preset(clean, points));
        return new Change(BuildCheck.OK, of(next));
    }

    /** Gives a preset a new name; changing only the case of its own name is allowed. */
    public Change rename(String name, String newName) {
        int index = indexOf(name);
        if (index < 0) {
            return unchanged(BuildCheck.PRESET_NOT_FOUND);
        }
        String clean = cleanName(newName);
        if (clean == null) {
            return unchanged(BuildCheck.PRESET_NAME_INVALID);
        }
        int other = indexOf(clean);
        if (other >= 0 && other != index) {
            return unchanged(BuildCheck.PRESET_NAME_TAKEN);
        }
        List<Preset> next = new ArrayList<Preset>(presets);
        next.set(index, new Preset(clean, presets.get(index).points()));
        return new Change(BuildCheck.OK, of(next));
    }

    /** Replaces a preset's points and keeps its name and place. */
    public Change overwrite(String name, Allocation points) {
        int index = indexOf(name);
        if (index < 0) {
            return unchanged(BuildCheck.PRESET_NOT_FOUND);
        }
        List<Preset> next = new ArrayList<Preset>(presets);
        next.set(index, new Preset(presets.get(index).name(), points));
        return new Change(BuildCheck.OK, of(next));
    }

    public Change delete(String name) {
        int index = indexOf(name);
        if (index < 0) {
            return unchanged(BuildCheck.PRESET_NOT_FOUND);
        }
        List<Preset> next = new ArrayList<Preset>(presets);
        next.remove(index);
        return new Change(BuildCheck.OK, of(next));
    }

    private Change unchanged(BuildCheck check) {
        return new Change(check, this);
    }

    private int indexOf(String name) {
        if (name == null) {
            return -1;
        }
        String key = name.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).name().toLowerCase(Locale.ROOT).equals(key)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PresetList && presets.equals(((PresetList) other).presets);
    }

    @Override
    public int hashCode() {
        return presets.hashCode();
    }

    @Override
    public String toString() {
        return presets.toString();
    }
}
