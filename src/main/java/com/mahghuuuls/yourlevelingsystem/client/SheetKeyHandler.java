package com.mahghuuuls.yourlevelingsystem.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Opens the character sheet when its key is pressed in the world. Read each client tick, so a press
 * through the key binding counts; on the altar screen the screen itself reads the key.
 */
final class SheetKeyHandler {

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        while (ClientState.SHEET_KEY.isPressed()) {
            if (minecraft.currentScreen == null && minecraft.player != null) {
                SheetScreen.open(null);
            }
        }
    }
}
