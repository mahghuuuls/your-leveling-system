package com.mahghuuuls.yourlevelingsystem.server;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantSource;
import com.mahghuuuls.yourlevelingsystem.server.stat.StatRegistry;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * What the public API calls: stat registration goes to the stat registry, grants go to the running
 * server's grant service, the same path as the command.
 */
public final class ApiBackend implements YourLevelingSystemApi.Backend {

    private final StatRegistry stats;
    private final Supplier<GrantService> grants;
    private final BooleanSupplier onServerThread;

    /**
     * @param grants the running server's grant service, or null when no server runs
     * @param onServerThread true when the caller runs on the logical server thread
     */
    public ApiBackend(StatRegistry stats, Supplier<GrantService> grants, BooleanSupplier onServerThread) {
        this.stats = stats;
        this.grants = grants;
        this.onServerThread = onServerThread;
    }

    @Override
    public void registerStat(Stat stat) {
        stats.registerStat(stat);
    }

    @Override
    public GrantResult grant(GrantRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("the grant request is null");
        }
        GrantService service = grants.get();
        if (service == null) {
            throw new IllegalStateException("no server is running; grant while a server runs");
        }
        if (!onServerThread.getAsBoolean()) {
            throw new IllegalStateException("grants must run on the logical server thread; schedule the call there first");
        }
        return service.grant(request, GrantSource.API);
    }
}
