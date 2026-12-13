package com.mahghuuuls.yourlevelingsystem.altar;

import net.minecraft.tileentity.TileEntity;

/**
 * The altar's tile entity. It exists only so the client can draw the floating book over each altar
 * (REQ-060). It holds no data, saves nothing beyond the block position, and does not tick: the
 * client renderer keeps the book's motion itself.
 */
public final class AltarTileEntity extends TileEntity {

    /** The tile entity's registry name, so the client can find the class without naming it. */
    public static final String NAME = "altar";
}
