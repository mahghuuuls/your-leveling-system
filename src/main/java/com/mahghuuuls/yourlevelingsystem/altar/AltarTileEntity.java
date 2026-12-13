package com.mahghuuuls.yourlevelingsystem.altar;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;

/**
 * The altar's tile entity. It exists only so the client can draw the floating book over each altar.
 * It holds no data, saves nothing beyond the block position, and does not tick: the client renderer
 * keeps the book's motion itself.
 */
public final class AltarTileEntity extends TileEntity {

    /** The tile entity's registry name. */
    public static final String NAME = "altar";

    /**
     * The block and the space above it, where the book floats. The default box is the block's
     * collision box, so the game would skip drawing the book while only the book is in view.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos, pos.add(1, 2, 1));
    }
}
