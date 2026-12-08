package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.jawms.api.ManaApi;
import com.mahghuuuls.jawms.api.ManaContribution;
import com.mahghuuuls.jawms.api.ManaContributionPublicationStatus;
import com.mahghuuuls.jawms.api.ManaProfileGeneration;
import com.mahghuuuls.jawms.api.ManaProfileReadiness;
import com.mahghuuuls.jawms.api.ManaReadinessProvider;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Tells JAWMS, once per mana profile generation, that this mod's totals for the player are set.
 * The readiness group itself is empty: the values come through the contextual provider, which
 * JAWMS reads when it accepts the profile, and JAWMS adds readiness and contextual contributions
 * together. Server thread only.
 */
final class ManaReadiness {

    /** Ticks a new profile may wait for this mod's totals before it is released without them. */
    static final int WAIT_TICKS = 60;

    private ManaReadinessProvider provider;
    private final PlayerTotals totals;
    private final Consumer<String> warnings;
    private final Map<UUID, ManaProfileGeneration> published = new HashMap<UUID, ManaProfileGeneration>();
    private final Map<UUID, Integer> waiting = new HashMap<UUID, Integer>();
    private final Set<ManaContributionPublicationStatus> warned = EnumSet.noneOf(ManaContributionPublicationStatus.class);
    private boolean warnedLate;

    ManaReadiness(PlayerTotals totals, Consumer<String> warnings) {
        this.totals = totals;
        this.warnings = warnings;
    }

    /** Called once JAWMS registered the readiness provider; until then nothing is published. */
    void attach(ManaReadinessProvider provider) {
        this.provider = provider;
    }

    /** Called when the totals were set: releases the player's current profile generation. */
    void publish(EntityPlayerMP player) {
        if (provider == null) {
            return;
        }
        Optional<ManaProfileGeneration> token = provider.getGeneration(player);
        UUID id = player.getUniqueID();
        if (!token.isPresent()) {
            if (ManaApi.getProfileReadiness(player) == ManaProfileReadiness.PENDING) {
                waiting.putIfAbsent(id, 0);
            } else {
                waiting.remove(id);
            }
            return;
        }
        if (token.get().equals(published.get(id))) {
            waiting.remove(id);
            return;
        }
        ManaContributionPublicationStatus status = provider.completeInitial(player, token.get(), ManaContribution.EMPTY).getStatus();
        switch (status) {
            case INITIAL_RECORDED:
            case ALREADY_COMPLETED:
            case ALREADY_ACCEPTED:
                published.put(id, token.get());
                waiting.remove(id);
                break;
            case BUSY:
                break;
            default:
                waiting.remove(id);
                if (warned.add(status)) {
                    warnings.accept("JAWMS refused this mod's mana readiness for " + player.getName() + " with " + status
                            + "; the mana profile goes on without waiting for this mod.");
                }
        }
    }

    /** A login, respawn or dimension change may have started a new profile generation. */
    void expect(EntityPlayerMP player) {
        waiting.put(player.getUniqueID(), 0);
    }

    /**
     * Each tick, only for players in {@link #expect}: publish once this mod set their totals, or,
     * after {@link #WAIT_TICKS}, release the profile without them so mana does not become
     * unavailable.
     */
    void tick(EntityPlayerMP player) {
        Integer ticks = waiting.get(player.getUniqueID());
        if (ticks == null) {
            return;
        }
        if (totals.known(player.getUniqueID())) {
            publish(player);
        } else if (ticks >= WAIT_TICKS) {
            if (!warnedLate) {
                warnedLate = true;
                warnings.accept("This mod's JAWMS totals for " + player.getName() + " were not set within " + WAIT_TICKS
                        + " ticks; the mana profile goes on without them. Later cases are not reported.");
            }
            waiting.remove(player.getUniqueID());
            totals.set(player.getUniqueID(), 0, 0);
            publish(player);
        } else {
            waiting.put(player.getUniqueID(), ticks + 1);
        }
    }

    boolean waiting(UUID player) {
        return waiting.containsKey(player);
    }

    void forget(UUID player) {
        published.remove(player);
        waiting.remove(player);
    }
}
