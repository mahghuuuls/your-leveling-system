package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.config.YlsConfig;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The small sign at the top left of the HUD that shows the player's unspent points while there are
 * any, from the last player state the server sent. No XP bar. Off with the client setting
 * {@code unspent_points_hud_enabled}; hidden with the debug screen, which uses the same corner.
 * When boss bars are drawn and the sign would reach them, it moves below them. Hidden while the
 * altar or the sheet is open, which show the points themselves.
 */
final class UnspentPointsHud {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    /** Distance of the sign from the screen's top and left edges, in GUI pixels. */
    static final int MARGIN = 2;
    /** Space between the sign's edge and its text, in GUI pixels. */
    static final int PADDING = 3;

    private boolean enabled;
    /** Left edge and bottom of the boss bars drawn this frame; bottom 0 when none. */
    private int bossLeft;
    private int bossBottom;

    UnspentPointsHud() {
        reload();
    }

    private void reload() {
        enabled = RuleSetLoader.loadUnspentPointsHudEnabled(YlsConfig.client, LOGGER::warn);
        LOGGER.debug("Unspent points sign {}", enabled ? "on" : "off");
    }

    /** After the config file syncs on a change made in the in-game config screen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            reload();
        }
    }

    @SubscribeEvent
    public void onOverlayStart(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            bossLeft = Integer.MAX_VALUE;
            bossBottom = 0;
        }
    }

    /** Each boss bar about to be drawn: its name is centered above the 182-pixel bar, which is 5 high. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBossBar(RenderGameOverlayEvent.BossInfo event) {
        ScaledResolution resolution = event.getResolution();
        int nameWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(event.getBossInfo().getName().getFormattedText());
        bossLeft = Math.min(bossLeft, UnspentSign.bossLeft(event.getX(), resolution.getScaledWidth(), nameWidth));
        bossBottom = Math.max(bossBottom, event.getY() + 5);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        PlayerStateMessage state = ClientState.playerState();
        // The altar and the sheet show the unspent points themselves, so the sign hides behind them.
        // It is drawn after the whole HUD, so it also hides while the open chat or the Tab list
        // could reach the top left corner on a small screen.
        if (minecraft.gameSettings.showDebugInfo || minecraft.currentScreen instanceof AltarScreen
                || minecraft.currentScreen instanceof SheetScreen || minecraft.currentScreen instanceof GuiChat
                || minecraft.gameSettings.keyBindPlayerList.isKeyDown() || !UnspentSign.shows(enabled, state)) {
            return;
        }
        FontRenderer font = minecraft.fontRenderer;
        String text = I18n.format(UnspentSign.key(state.unspent()), state.unspent());
        int width = font.getStringWidth(text) + 2 * PADDING;
        int height = font.FONT_HEIGHT + 2 * PADDING;
        int top = UnspentSign.top(MARGIN, MARGIN + width, bossLeft, bossBottom);
        Gui.drawRect(MARGIN, top, MARGIN + width, top + height, 0xA0000000);
        font.drawStringWithShadow(text, MARGIN + PADDING, top + PADDING, 0xFFFF55);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        // Gui.drawRect turns blending off; the HUD drawn after this expects it on.
        GlStateManager.enableBlend();
    }
}
