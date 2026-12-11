package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeIcon;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the pack's icon for an attribute at 8x8, one line of text high: an item's icon or a texture. The server checked
 * item IDs; here each icon is checked once, and one that cannot be drawn (a texture that does not
 * load, an item this client lacks or has no model for) is skipped with a client log warning, so the
 * attribute shows its name alone. The results last until the next rules sync, disconnect or
 * resource reload.
 */
final class AttributeIcons {

    /** The drawn size: one line of text high, so the icon is no taller than the name beside it. */
    static final int SIZE = 8;
    /** Items and pack textures are drawn at their own 16 pixels, scaled down to {@link #SIZE}. */
    private static final int SOURCE_SIZE = 16;

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    /** Icon text to an {@link ItemStack}, a {@link ResourceLocation}, or {@link #NONE}; client thread only. */
    private static final Map<String, Object> RESOLVED = new HashMap<String, Object>();
    private static final Object NONE = new Object();

    private AttributeIcons() {
    }

    /** Forgets every checked icon, so the next draw checks again. */
    static void clear() {
        RESOLVED.clear();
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
            // A slotless container screen draws with the depth test off; a 3D item model needs it,
            // or its back faces show. Its depth is cleared after, so a later prompt or menu drawn at
            // a lower z still covers it, and the depth test is left as it was.
            boolean depthWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale((float) SIZE / SOURCE_SIZE, (float) SIZE / SOURCE_SIZE, 1);
            GlStateManager.enableDepth();
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI((ItemStack) icon, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
            if (!depthWasOn) {
                GlStateManager.disableDepth();
            }
            GlStateManager.popMatrix();
        } else if (icon instanceof ResourceLocation) {
            mc.getTextureManager().bindTexture((ResourceLocation) icon);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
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
        AttributeIcon parsed = AttributeIcon.parse(text);
        if (parsed == null) {
            LOGGER.warn("Attribute icon '{}' is not an item ID or a texture ending in .png; the attribute shows no icon.", text);
            return NONE;
        }
        if (parsed.kind() == AttributeIcon.Kind.TEXTURE) {
            ResourceLocation location = new ResourceLocation(parsed.location());
            try {
                Minecraft.getMinecraft().getResourceManager().getResource(location).close();
                return location;
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Attribute icon texture '{}' cannot be loaded ({}); the attribute shows no icon.", text, e.toString());
                return NONE;
            }
        }
        Item item = Item.getByNameOrId(parsed.location());
        if (item == null) {
            LOGGER.warn("Attribute icon item '{}' is not registered on this client; the attribute shows no icon.", text);
            return NONE;
        }
        ItemStack stack = new ItemStack(item, 1, parsed.metadata());
        ItemModelMesher models = Minecraft.getMinecraft().getRenderItem().getItemModelMesher();
        if (stack.isEmpty() || models.getItemModel(stack) == models.getModelManager().getMissingModel()) {
            LOGGER.warn("Attribute icon item '{}' has no model to draw (an empty item or unknown metadata); the attribute shows no icon.", text);
            return NONE;
        }
        return stack;
    }
}
