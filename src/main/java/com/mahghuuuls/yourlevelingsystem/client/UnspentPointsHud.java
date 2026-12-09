package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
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
 */
final class UnspentPointsHud {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    /** Distance of the sign from the screen's top and left edges, in GUI pixels. */
    static final int MARGIN = 2;
    /** Space between the sign's edge and its text, in GUI pixels. */
    static final int PADDING = 3;

    private boolean enabled;

    UnspentPointsHud() {
        reload();
    }

    private void reload() {
        enabled = RuleSetLoader.loadUnspentPointsHudEnabled(LOGGER::warn);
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
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        PlayerStateMessage state = ClientState.playerState();
        if (minecraft.gameSettings.showDebugInfo || !UnspentSign.shows(enabled, state)) {
            return;
        }
        FontRenderer font = minecraft.fontRenderer;
        String text = I18n.format(UnspentSign.key(state.unspent()), state.unspent());
        int width = font.getStringWidth(text) + 2 * PADDING;
        int height = font.FONT_HEIGHT + 2 * PADDING;
        Gui.drawRect(MARGIN, MARGIN, MARGIN + width, MARGIN + height, 0xA0000000);
        font.drawStringWithShadow(text, MARGIN + PADDING, MARGIN + PADDING, 0xFFFF55);
    }
}
