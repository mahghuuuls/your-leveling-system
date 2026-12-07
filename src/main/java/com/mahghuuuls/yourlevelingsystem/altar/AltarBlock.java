package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.Tags;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The placed block where players spend points. Using it opens the altar screen with a server-held
 * session for that player; any number of players can use one altar at once. Rock material, so it
 * drops itself only when broken with a pickaxe.
 */
public final class AltarBlock extends Block {

    public static final String NAME = "altar";

    public AltarBlock() {
        super(Material.ROCK);
        setRegistryName(Tags.MOD_ID, NAME);
        setTranslationKey(Tags.MOD_ID + "." + NAME);
        setCreativeTab(CreativeTabs.DECORATIONS);
        setHardness(5.0F);
        setResistance(2000.0F);
        setSoundType(SoundType.STONE);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && player instanceof EntityPlayerMP) {
            player.openGui(Tags.MOD_ID, AltarGuiHandler.ALTAR_SCREEN, world, pos.getX(), pos.getY(), pos.getZ());
            if (player.openContainer instanceof AltarContainer) {
                ((AltarContainer) player.openContainer).opened();
            }
        }
        return true;
    }
}
