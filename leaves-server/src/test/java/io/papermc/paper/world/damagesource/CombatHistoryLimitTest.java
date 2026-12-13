package io.papermc.paper.world.damagesource;

import net.minecraft.world.damagesource.CombatEntry;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.bukkit.support.environment.VanillaFeature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.leavesmc.leaves.LeavesConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@VanillaFeature
class CombatHistoryLimitTest {
    private final int originalLimit = LeavesConfig.performance.maxTrackingCombatEntries;

    @AfterEach
    void restoreLimit() {
        LeavesConfig.performance.maxTrackingCombatEntries = this.originalLimit;
    }

    @Test
    void repeatedZeroDamageKeepsRecentHistoryUntilCombatExpires() {
        LeavesConfig.performance.maxTrackingCombatEntries = 3;
        LivingEntity mob = mock(LivingEntity.class);
        when(mob.isAlive()).thenReturn(true);
        DamageSource source = mock(DamageSource.class);
        when(source.getEntity()).thenReturn(mob);
        CombatTracker tracker = new CombatTracker(mob);
        CombatEntry[] hits = new CombatEntry[100];
        for (int i = 0; i < hits.length; i++) {
            mob.tickCount += 20;
            hits[i] = new CombatEntry(source, 0.0F, null, 0.0F);
            tracker.recordDamageAndCheckCombatState(hits[i]);
            assertEquals(Math.min(i + 1, 3), tracker.entries.size());
        }
        for (int i = 0; i < 3; i++) {
            assertSame(hits[hits.length - 3 + i], tracker.entries.get(i));
        }
        mob.tickCount += 300;
        tracker.recheckStatus();
        assertTrue(tracker.inCombat);
        assertEquals(3, tracker.entries.size());
        mob.tickCount++;
        tracker.recheckStatus();
        assertTrue(tracker.entries.isEmpty());
    }

    @Test
    void loweringTheLimitTrimsExistingHistoryOnTheNextHit() {
        LivingEntity mob = mock(LivingEntity.class);
        CombatTracker tracker = new CombatTracker(mob);
        DamageSource source = mock(DamageSource.class);
        LeavesConfig.performance.maxTrackingCombatEntries = 0;
        for (int i = 0; i < 10; i++) {
            tracker.recordDamageAndCheckCombatState(new CombatEntry(source, 1.0F, null, 0.0F));
        }
        assertEquals(10, tracker.entries.size());
        LeavesConfig.performance.maxTrackingCombatEntries = 1;
        CombatEntry latest = new CombatEntry(source, 2.0F, null, 0.0F);
        tracker.recordDamageAndCheckCombatState(latest);
        assertEquals(1, tracker.entries.size());
        assertSame(latest, tracker.entries.getFirst());
    }
}
