package com.mahghuuuls.yourlevelingsystem.core.build;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The icon text of an attribute, the one place its form is defined: an item ID with an optional
 * {@code @metadata} from 0 to 32767, or a texture resource location ending in {@code .png}.
 */
public final class AttributeIcon {

    public enum Kind {
        ITEM,
        TEXTURE
    }

    private static final Pattern ITEM = Pattern.compile(
            "([a-z0-9_.-]+:[a-z0-9_./-]+)(?:@(3276[0-7]|327[0-5][0-9]|32[0-6][0-9]{2}|3[01][0-9]{3}|[12]?[0-9]{1,4}))?");
    private static final Pattern TEXTURE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+\\.png");

    private final Kind kind;
    private final String location;
    private final int metadata;
    private final String text;

    private AttributeIcon(Kind kind, String location, int metadata, String text) {
        this.kind = kind;
        this.location = location;
        this.metadata = metadata;
        this.text = text;
    }

    /** The icon the text names, in any letter case, or null when the text is neither form. */
    public static AttributeIcon parse(String text) {
        if (text == null) {
            return null;
        }
        String lower = text.trim().toLowerCase(Locale.ROOT);
        if (TEXTURE.matcher(lower).matches()) {
            return new AttributeIcon(Kind.TEXTURE, lower, 0, lower);
        }
        Matcher item = ITEM.matcher(lower);
        if (item.matches()) {
            int metadata = item.group(2) == null ? 0 : Integer.parseInt(item.group(2));
            return new AttributeIcon(Kind.ITEM, item.group(1), metadata, lower);
        }
        return null;
    }

    public Kind kind() {
        return kind;
    }

    /** The item ID without its metadata, or the texture resource location. */
    public String location() {
        return location;
    }

    /** The item metadata; 0 for a texture or when none was given. */
    public int metadata() {
        return metadata;
    }

    /** The icon text in lower case, as the config gives it and the rules sync sends it. */
    public String text() {
        return text;
    }
}
