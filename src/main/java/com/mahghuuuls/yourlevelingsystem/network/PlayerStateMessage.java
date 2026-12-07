package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server to client: the player's progression as the server computed it. */
public final class PlayerStateMessage implements IMessage {

    private long totalXp;
    private int level;
    private boolean atCap;
    private long xpIntoLevel;
    private long xpForNextLevel;
    private int budget;
    private int unspent;
    private Allocation applied = Allocation.empty();

    /** For Forge, which decodes into an empty instance. */
    public PlayerStateMessage() {
    }

    public PlayerStateMessage(LevelProgress progress, Allocation applied) {
        this.totalXp = progress.totalXp();
        this.level = progress.level();
        this.atCap = progress.atCap();
        this.xpIntoLevel = progress.xpIntoLevel();
        this.xpForNextLevel = progress.xpForNextLevel();
        this.budget = progress.budget();
        this.applied = applied;
        this.unspent = BuildRules.unspent(progress.budget(), applied.total());
    }

    public long totalXp() {
        return totalXp;
    }

    public int level() {
        return level;
    }

    public boolean atCap() {
        return atCap;
    }

    public long xpIntoLevel() {
        return xpIntoLevel;
    }

    public long xpForNextLevel() {
        return xpForNextLevel;
    }

    public int budget() {
        return budget;
    }

    /** Budget minus the applied build. */
    public int unspent() {
        return unspent;
    }

    public Allocation applied() {
        return applied;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(totalXp);
        buf.writeInt(level);
        buf.writeBoolean(atCap);
        buf.writeLong(xpIntoLevel);
        buf.writeLong(xpForNextLevel);
        buf.writeInt(budget);
        buf.writeInt(unspent);
        NetworkCodec.writeAllocation(buf, applied);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        totalXp = buf.readLong();
        level = buf.readInt();
        atCap = buf.readBoolean();
        xpIntoLevel = buf.readLong();
        xpForNextLevel = buf.readLong();
        budget = buf.readInt();
        unspent = buf.readInt();
        applied = NetworkCodec.readAllocation(buf);
    }

    public static final class Handler implements IMessageHandler<PlayerStateMessage, IMessage> {

        @Override
        public IMessage onMessage(final PlayerStateMessage message, MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler)
                    .addScheduledTask(() -> YlsNetwork.clientBridge.onPlayerState(message));
            return null;
        }
    }
}
