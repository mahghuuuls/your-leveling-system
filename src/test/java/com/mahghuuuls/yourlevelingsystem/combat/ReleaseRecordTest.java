package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which projectiles take the bonus of a release. */
class ReleaseRecordTest {

    private static final long TICK = 1200;

    private static ReleaseRecord releaseOf(Object stack) {
        ReleaseRecord release = new ReleaseRecord();
        release.start(stack, TICK, HitScaling.bonus(20.0), "Player2", "minecraft:bow", "minecraft:bow");
        return release;
    }

    @Test
    void everyProjectileOfTheReleaseMatches() {
        Object bow = new Object();
        ReleaseRecord release = releaseOf(bow);
        for (int bolt = 0; bolt < 3; bolt++) {
            assertTrue(release.matches(bow, TICK), "projectile " + bolt);
        }
        assertEquals(20.0, release.hit().bonusPercent(), 1e-9);
    }

    @Test
    void aShooterWithAnotherActiveStackDoesNotMatch() {
        ReleaseRecord release = releaseOf(new Object());
        assertFalse(release.matches(new Object(), TICK), "a skeleton or another player in the same tick");
        assertFalse(release.matches(null, TICK), "a shooter that uses nothing");
    }

    @Test
    void anEqualStackIsNotTheSameStack() {
        ReleaseRecord release = releaseOf(new String("minecraft:bow"));
        assertFalse(release.matches(new String("minecraft:bow"), TICK));
    }

    @Test
    void aLaterTickDoesNotMatchAndClearsTheRecord() {
        Object bow = new Object();
        ReleaseRecord release = releaseOf(bow);
        assertFalse(release.matches(bow, TICK + 1));
        assertFalse(release.matches(bow, TICK), "the record is cleared after its tick");
    }

    @Test
    void aClearedRecordMatchesNothing() {
        Object bow = new Object();
        ReleaseRecord release = releaseOf(bow);
        release.clear();
        assertFalse(release.matches(bow, TICK));
        assertFalse(new ReleaseRecord().matches(null, 0), "no release yet");
    }
}
