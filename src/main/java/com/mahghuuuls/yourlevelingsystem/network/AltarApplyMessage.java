package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server: apply the staged build of the open altar screen. It carries nothing; the
 * server applies the build it holds. The handler lives in the {@code altar} package.
 */
public final class AltarApplyMessage implements IMessage {

    @Override
    public void toBytes(ByteBuf buf) {
    }

    @Override
    public void fromBytes(ByteBuf buf) {
    }
}
