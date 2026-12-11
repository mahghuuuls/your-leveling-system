package com.mahghuuuls.yourlevelingsystem.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;

/**
 * A vanilla button that may be lower than 20 pixels. Vanilla draws only the top rows of its
 * 20-pixel button picture, which cuts off the dark bottom edge; this one draws the top rows and
 * then the picture's bottom rows, so the button keeps its whole frame at any height.
 */
class CompactButton extends GuiButton {

    /** Rows of the vanilla button picture that form its bottom edge: the shadow and the outline. */
    static final int BOTTOM_ROWS = 3;
    private static final int PICTURE_HEIGHT = 20;
    private static final int PICTURE_WIDTH = 200;
    private static final int PICTURE_TOP = 46;

    CompactButton(int id, int x, int y, int width, int height, String label) {
        super(id, x, y, width, height, label);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
        if (!visible) {
            return;
        }
        if (height >= PICTURE_HEIGHT) {
            super.drawButton(mc, mouseX, mouseY, partialTicks);
            return;
        }
        mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
        GlStateManager.color(1, 1, 1, 1);
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        int v = PICTURE_TOP + getHoverState(hovered) * PICTURE_HEIGHT;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        int half = width / 2;
        int top = height - BOTTOM_ROWS;
        int bottomV = v + PICTURE_HEIGHT - BOTTOM_ROWS;
        drawTexturedModalRect(x, y, 0, v, half, top);
        drawTexturedModalRect(x + half, y, PICTURE_WIDTH - half, v, half, top);
        drawTexturedModalRect(x, y + top, 0, bottomV, half, BOTTOM_ROWS);
        drawTexturedModalRect(x + half, y + top, PICTURE_WIDTH - half, bottomV, half, BOTTOM_ROWS);
        mouseDragged(mc, mouseX, mouseY);
        int color = packedFGColour != 0 ? packedFGColour : !enabled ? 0xA0A0A0 : hovered ? 0xFFFFA0 : 0xE0E0E0;
        drawCenteredString(mc.fontRenderer, displayString, x + width / 2, y + (height - 8) / 2, color);
    }
}
