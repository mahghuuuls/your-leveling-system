package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server: pin or unpin one stat on the sender's sheet Overview. Intent only; the build
 * service decides. The handler lives in the {@code server} package.
 */
public final class FavoriteToggleMessage implements IMessage {

    /** Longest stat ID read, in characters; a longer one is refused. */
    public static final int MAX_ID_LENGTH = 256;

    private String statId = "";

    /** For Forge, which decodes into an empty instance. */
    public FavoriteToggleMessage() {
    }

    public FavoriteToggleMessage(String statId) {
        this.statId = statId;
    }

    public String statId() {
        return statId;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, statId);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        statId = ByteBufUtils.readUTF8String(buf);
        if (statId.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("stat ID longer than " + MAX_ID_LENGTH + " characters");
        }
    }
}
