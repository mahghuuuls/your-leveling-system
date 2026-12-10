package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AttributeIconTest {

    @Test
    void anItemIdWithoutMetadataUsesZero() {
        AttributeIcon icon = AttributeIcon.parse(" Minecraft:Iron_Sword ");
        assertEquals(AttributeIcon.Kind.ITEM, icon.kind());
        assertEquals("minecraft:iron_sword", icon.location());
        assertEquals(0, icon.metadata());
        assertEquals("minecraft:iron_sword", icon.text());
    }

    @Test
    void metadataIsSplitFromTheItemId() {
        AttributeIcon icon = AttributeIcon.parse("minecraft:dye@4");
        assertEquals("minecraft:dye", icon.location());
        assertEquals(4, icon.metadata());
        assertEquals("minecraft:dye@4", icon.text());
    }

    @Test
    void metadataRunsFromZeroTo32767() {
        assertEquals(0, AttributeIcon.parse("minecraft:wool@0").metadata());
        assertEquals(32767, AttributeIcon.parse("minecraft:wool@32767").metadata());
        assertEquals(29999, AttributeIcon.parse("minecraft:wool@29999").metadata());
        assertNull(AttributeIcon.parse("minecraft:wool@32768"));
        assertNull(AttributeIcon.parse("minecraft:wool@40000"));
        assertNull(AttributeIcon.parse("minecraft:wool@-1"));
        assertNull(AttributeIcon.parse("minecraft:wool@"));
    }

    @Test
    void aPngPathIsATexture() {
        AttributeIcon icon = AttributeIcon.parse("MyPack:textures/icons/strength.png");
        assertEquals(AttributeIcon.Kind.TEXTURE, icon.kind());
        assertEquals("mypack:textures/icons/strength.png", icon.location());
        assertEquals(0, icon.metadata());
    }

    @Test
    void textOfNeitherFormIsRefused() {
        assertNull(AttributeIcon.parse(null));
        assertNull(AttributeIcon.parse(""));
        assertNull(AttributeIcon.parse("iron_sword"));
        assertNull(AttributeIcon.parse("minecraft:iron sword"));
        assertNull(AttributeIcon.parse("minecraft:"));
        assertNull(AttributeIcon.parse(":iron_sword"));
    }
}
