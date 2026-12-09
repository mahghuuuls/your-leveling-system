package com.mahghuuuls.yourlevelingsystem.server;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.network.FavoriteToggleMessage;
import com.mahghuuuls.yourlevelingsystem.network.SheetOpenMessage;
import com.mahghuuuls.yourlevelingsystem.network.StatSnapshotMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.stat.PreviewLine;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server-side handlers of the character sheet's requests. Each runs on the server thread, acts only
 * for the sender, and never changes the build, the presets or the timers. A request with no running
 * session is ignored.
 */
public final class SheetMessageHandlers {

    /** Server ticks between two snapshots for one player; a faster request is ignored. */
    static final long SNAPSHOT_INTERVAL_TICKS = 10;

    private SheetMessageHandlers() {
    }

    public static final class Open implements IMessageHandler<SheetOpenMessage, IMessage> {

        private final Supplier<ServerSession> session;
        private final Map<UUID, Long> lastSnapshot = new HashMap<UUID, Long>();

        public Open(Supplier<ServerSession> session) {
            this.session = session;
        }

        @Override
        public IMessage onMessage(SheetOpenMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                ServerSession running = session.get();
                if (running == null) {
                    return;
                }
                long now = running.data().serverClock();
                Long last = lastSnapshot.get(player.getUniqueID());
                if (last != null && now >= last && now - last < SNAPSHOT_INTERVAL_TICKS) {
                    return;
                }
                lastSnapshot.put(player.getUniqueID(), now);
                YlsNetwork.CHANNEL.sendTo(snapshot(running, player), player);
            });
            return null;
        }
    }

    public static final class Toggle implements IMessageHandler<FavoriteToggleMessage, IMessage> {

        private final Supplier<ServerSession> session;

        public Toggle(Supplier<ServerSession> session) {
            this.session = session;
        }

        @Override
        public IMessage onMessage(final FavoriteToggleMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                ServerSession running = session.get();
                if (running != null) {
                    running.builds().toggleFavorite(player.getUniqueID(), player.getName(), message.statId(),
                            running.previews().available(message.statId()));
                }
            });
            return null;
        }
    }

    static StatSnapshotMessage snapshot(ServerSession running, EntityPlayerMP player) {
        Allocation applied = running.builds().applied(player.getUniqueID());
        List<StatSnapshotMessage.AttributeRow> attributes = new ArrayList<StatSnapshotMessage.AttributeRow>();
        for (AttributeDefinition attribute : running.builds().rules().attributes()) {
            attributes.add(new StatSnapshotMessage.AttributeRow(attribute.id(), attribute.displayName(), attribute.description(),
                    applied.points(attribute.id())));
        }
        List<StatSnapshotMessage.StatRow> stats = new ArrayList<StatSnapshotMessage.StatRow>();
        for (PreviewLine line : running.previews().snapshot(player, player.getName(), applied)) {
            stats.add(new StatSnapshotMessage.StatRow(line.statId(), line.displayName(), line.preview().mode().name(),
                    line.preview().live(), line.preview().valueName(), line.fallback()));
        }
        return new StatSnapshotMessage(attributes, stats);
    }
}
