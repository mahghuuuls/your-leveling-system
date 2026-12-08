package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.ArrayList;
import java.util.List;

/** A test provider's stat: it records every total it receives and can be made to fail. */
final class FakeStat implements Stat {

    final List<Double> received = new ArrayList<Double>();
    private final String id;
    private final StatKind kind;
    RuntimeException failure;

    FakeStat(String id, StatKind kind) {
        this.id = id;
        this.kind = kind;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String displayName() {
        return "Fake " + id;
    }

    @Override
    public StatKind kind() {
        return kind;
    }

    @Override
    public void apply(EntityPlayerMP player, double total) {
        if (failure != null) {
            throw failure;
        }
        received.add(total);
    }

    /** The last total received; 0 when none was. */
    double current() {
        return received.isEmpty() ? 0 : received.get(received.size() - 1);
    }
}
