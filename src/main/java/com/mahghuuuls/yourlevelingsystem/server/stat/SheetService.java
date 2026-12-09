package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.network.StatSnapshotMessage;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * The server side of the character sheet. It answers a sheet request with a snapshot of the
 * applied build (the player state is sent on every change to the player), at most once every {@link #SNAPSHOT_INTERVAL_TICKS} per player (a
 * request inside that window is answered when it ends), and decides whether a stat may be pinned.
 * It never changes the build, the presets or the timers.
 */
public final class SheetService {

    /** Server ticks between two answers for one player. */
    public static final long SNAPSHOT_INTERVAL_TICKS = 10;

    /** Sends the answer to a sheet request, {@link #snapshot}, if the player is online. */
    public interface Replier {
        void reply(SheetService sheets, UUID player);
    }

    private final BuildService builds;
    private final PreviewService previews;
    private final LongSupplier clock;
    private final DebugLog debug;
    private final Replier replier;
    private final SnapshotThrottle throttle = new SnapshotThrottle(SNAPSHOT_INTERVAL_TICKS);

    public SheetService(BuildService builds, PreviewService previews, LongSupplier clock, DebugLog debug, Replier replier) {
        this.builds = builds;
        this.previews = previews;
        this.clock = clock;
        this.debug = debug;
        this.replier = replier;
    }

    /** A sheet request from {@code player}: answered now, or when the player's window ends. */
    public void open(UUID player, String name) {
        boolean now = throttle.request(player, clock.getAsLong());
        debug.log("sheet request player=%s answer=%s", name, now ? "now" : "deferred");
        if (now) {
            replier.reply(this, player);
        }
    }

    /** Each server tick: answers the requests whose window has ended. */
    public void tick() {
        for (UUID player : throttle.due(clock.getAsLong())) {
            replier.reply(this, player);
        }
    }

    public void forget(UUID player) {
        throttle.forget(player);
    }

    /** Pins or unpins {@code statId}; a stat the server cannot show now can only be unpinned. */
    public boolean toggleFavorite(UUID player, String name, String statId) {
        return builds.toggleFavorite(player, name, statId, previews.available(statId));
    }

    /** Every attribute with its applied points and every stat the server can show, under the applied build. */
    public StatSnapshotMessage snapshot(EntityPlayerMP player, UUID id, String name) {
        Allocation applied = builds.applied(id);
        List<StatSnapshotMessage.AttributeRow> attributes = new ArrayList<StatSnapshotMessage.AttributeRow>();
        for (AttributeDefinition attribute : builds.rules().attributes()) {
            attributes.add(new StatSnapshotMessage.AttributeRow(attribute.id(), attribute.displayName(), attribute.description(),
                    applied.points(attribute.id())));
        }
        List<StatSnapshotMessage.StatRow> stats = new ArrayList<StatSnapshotMessage.StatRow>();
        for (PreviewLine line : previews.snapshot(player, name, applied)) {
            stats.add(new StatSnapshotMessage.StatRow(line.statId(), line.displayName(), line.preview().mode().name(),
                    line.preview().live(), line.preview().valueName(), line.fallback()));
        }
        return new StatSnapshotMessage(attributes, stats);
    }
}
