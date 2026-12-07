package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.Tags;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Registers the altar block and its item. The recipe is a JSON file in the mod's assets. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class AltarRegistration {

    private static AltarBlock altar;

    private AltarRegistration() {
    }

    /** The registered altar block; null before block registration. */
    public static AltarBlock altar() {
        return altar;
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        altar = new AltarBlock();
        event.getRegistry().register(altar);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(new ItemBlock(altar).setRegistryName(altar.getRegistryName()));
    }
}
