package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.Preset;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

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
    private PresetList presets = PresetList.empty();
    private Favorites favorites = Favorites.none();
    private long trialTicksLeft;
    private long cooldownTicksLeft;

    /** For Forge, which decodes into an empty instance. */
    public PlayerStateMessage() {
    }

    /**
     * @param trialTicksLeft    server ticks until the trial ends; 0 when none runs
     * @param cooldownTicksLeft server ticks until the cooldown ends; 0 when none runs
     */
    public PlayerStateMessage(LevelProgress progress, Allocation applied, PresetList presets, Favorites favorites,
            long trialTicksLeft, long cooldownTicksLeft) {
        this.presets = presets;
        this.favorites = favorites;
        this.trialTicksLeft = trialTicksLeft;
        this.cooldownTicksLeft = cooldownTicksLeft;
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

    public PresetList presets() {
        return presets;
    }

    /** Server ticks until the trial ends when this state was sent; 0 when none runs. */
    public long trialTicksLeft() {
        return trialTicksLeft;
    }

    /** Server ticks until the cooldown ends when this state was sent; 0 when none runs. */
    public long cooldownTicksLeft() {
        return cooldownTicksLeft;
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
        buf.writeInt(presets.size());
        for (Preset preset : presets.asList()) {
            ByteBufUtils.writeUTF8String(buf, preset.name());
            NetworkCodec.writeAllocation(buf, preset.points());
        }
        buf.writeLong(trialTicksLeft);
        buf.writeLong(cooldownTicksLeft);
        buf.writeInt(favorites.size());
        for (String id : favorites.asList()) {
            ByteBufUtils.writeUTF8String(buf, id);
        }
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
        int count = NetworkCodec.readSize(buf);
        List<Preset> decoded = new ArrayList<Preset>(count);
        for (int i = 0; i < count; i++) {
            decoded.add(new Preset(ByteBufUtils.readUTF8String(buf), NetworkCodec.readAllocation(buf)));
        }
        presets = PresetList.of(decoded);
        trialTicksLeft = buf.readLong();
        cooldownTicksLeft = buf.readLong();
        int favoriteCount = NetworkCodec.readSize(buf);
        List<String> ids = new ArrayList<String>(favoriteCount);
        for (int i = 0; i < favoriteCount; i++) {
            ids.add(ByteBufUtils.readUTF8String(buf));
        }
        favorites = Favorites.of(ids);
    }

    /** The stats the player pinned to the sheet's Overview, in pinned order. */
    public Favorites favorites() {
        return favorites;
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
