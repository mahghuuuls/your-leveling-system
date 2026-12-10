package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the pack's icon for an attribute at 16x16: an item's icon or a texture. The server checked
 * item IDs; a texture is checked here, once, and one that cannot be loaded is skipped with a log
 * warning, so the attribute shows its name alone.
 */
final class AttributeIcons {

    static final int SIZE = 16;

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    /** Icon text to an {@link ItemStack}, a {@link ResourceLocation}, or {@link #NONE}. */
    private static final Map<String, Object> RESOLVED = new HashMap<String, Object>();
    private static final Object NONE = new Object();

    private AttributeIcons() {
    }

    /** True when the attribute has an icon that can be drawn. */
    static boolean has(String attributeId) {
        return resolve(attributeId) != NONE;
    }

    /** Draws the attribute's icon with its top left at x, y; draws nothing when it has none. */
    static void draw(String attributeId, int x, int y) {
        Object icon = resolve(attributeId);
        Minecraft mc = Minecraft.getMinecraft();
        if (icon instanceof ItemStack) {
            GlStateManager.pushMatrix();
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI((ItemStack) icon, x, y);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableDepth();
            GlStateManager.popMatrix();
        } else if (icon instanceof ResourceLocation) {
            mc.getTextureManager().bindTexture((ResourceLocation) icon);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableBlend();
            Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, SIZE, SIZE, SIZE, SIZE);
        }
    }

    private static Object resolve(String attributeId) {
        RulesSyncMessage rules = ClientState.rules();
        String text = rules == null ? null : rules.attributeIcons().get(attributeId);
        if (text == null) {
            return NONE;
        }
        Object icon = RESOLVED.get(text);
        if (icon == null) {
            icon = load(text);
            RESOLVED.put(text, icon);
        }
        return icon;
    }

    private static Object load(String text) {
        if (text.endsWith(".png")) {
            ResourceLocation location = new ResourceLocation(text);
            try {
                Minecraft.getMinecraft().getResourceManager().getResource(location).close();
                return location;
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Attribute icon texture '{}' cannot be loaded ({}); the attribute shows no icon.", text, e.toString());
                return NONE;
            }
        }
        int at = text.indexOf('@');
        Item item = Item.getByNameOrId(at < 0 ? text : text.substring(0, at));
        if (item == null) {
            LOGGER.warn("Attribute icon item '{}' is not registered on this client; the attribute shows no icon.", text);
            return NONE;
        }
        int meta = at < 0 ? 0 : Integer.parseInt(text.substring(at + 1));
        return new ItemStack(item, 1, meta);
    }
}
