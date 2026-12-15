package dev.dailyrewards.data;

import dev.dailyrewards.data.StreakCalculator.DayState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreakCalculatorTest {

    private static final long TODAY = 20_000;
    private static final int CYCLE = 7;

    @Test
    void firstClaimStartsStreakAtOne() {
        assertEquals(1, StreakCalculator.nextStreak(PlayerData.EMPTY, TODAY, true));
        assertFalse(StreakCalculator.claimedToday(PlayerData.EMPTY, TODAY));
    }

    @Test
    void claimingNextDayContinuesStreak() {
        PlayerData yesterday = new PlayerData(TODAY - 1, 3);
        assertEquals(4, StreakCalculator.nextStreak(yesterday, TODAY, true));
    }

    @Test
    void missedDayResetsStreakWhenEnabled() {
        PlayerData twoDaysAgo = new PlayerData(TODAY - 2, 5);
        assertEquals(1, StreakCalculator.nextStreak(twoDaysAgo, TODAY, true));
        assertEquals(6, StreakCalculator.nextStreak(twoDaysAgo, TODAY, false));
    }

    @Test
    void claimedTodayIsDetected() {
        assertTrue(StreakCalculator.claimedToday(new PlayerData(TODAY, 2), TODAY));
    }

    @Test
    void cycleWrapsAfterLastDay() {
        assertEquals(7, StreakCalculator.cycleDay(7, CYCLE));
        assertEquals(1, StreakCalculator.cycleDay(8, CYCLE));
        assertEquals(3, StreakCalculator.cycleDay(17, CYCLE));
    }

    @Test
    void menuStatesBeforeClaim() {
        PlayerData yesterday = new PlayerData(TODAY - 1, 2); // сегодня будет день 3
        assertEquals(DayState.CLAIMED, StreakCalculator.stateOf(2, yesterday, TODAY, true, CYCLE));
        assertEquals(DayState.AVAILABLE, StreakCalculator.stateOf(3, yesterday, TODAY, true, CYCLE));
        assertEquals(DayState.LOCKED, StreakCalculator.stateOf(4, yesterday, TODAY, true, CYCLE));
    }

    @Test
    void menuStatesAfterClaim() {
        PlayerData today = new PlayerData(TODAY, 3);
        assertEquals(DayState.CLAIMED, StreakCalculator.stateOf(3, today, TODAY, true, CYCLE));
        assertEquals(DayState.LOCKED, StreakCalculator.stateOf(4, today, TODAY, true, CYCLE));
    }

    @Test
    void newCycleShowsOnlyFirstDayAvailable() {
        PlayerData endOfWeek = new PlayerData(TODAY - 1, 7);
        assertEquals(DayState.AVAILABLE, StreakCalculator.stateOf(1, endOfWeek, TODAY, true, CYCLE));
        assertEquals(DayState.LOCKED, StreakCalculator.stateOf(7, endOfWeek, TODAY, true, CYCLE));
    }
}
