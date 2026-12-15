package dev.dailyrewards.data;

/**
 * Чистая логика серии дней без зависимостей от сервера, поэтому её легко покрыть тестами.
 */
public final class StreakCalculator {

    public enum DayState { CLAIMED, AVAILABLE, LOCKED }

    private StreakCalculator() {
    }

    public static boolean claimedToday(PlayerData data, long today) {
        return data.hasClaimedEver() && data.lastClaimDay() == today;
    }

    /** Серия, которая будет у игрока после получения награды сегодня. */
    public static int nextStreak(PlayerData data, long today, boolean resetOnMiss) {
        if (!data.hasClaimedEver()) {
            return 1;
        }
        long gap = today - data.lastClaimDay();
        if (gap <= 0) {
            return data.streak();
        }
        if (gap == 1 || !resetOnMiss) {
            return data.streak() + 1;
        }
        return 1;
    }

    /** Номер дня цикла (с 1) для заданной серии. */
    public static int cycleDay(int streak, int cycleLength) {
        return ((streak - 1) % cycleLength) + 1;
    }

    /** Состояние конкретного дня цикла (с 1) для отображения в меню. */
    public static DayState stateOf(int day, PlayerData data, long today, boolean resetOnMiss, int cycleLength) {
        if (claimedToday(data, today)) {
            int current = cycleDay(data.streak(), cycleLength);
            return day <= current ? DayState.CLAIMED : DayState.LOCKED;
        }
        int next = cycleDay(nextStreak(data, today, resetOnMiss), cycleLength);
        if (day < next) {
            return DayState.CLAIMED;
        }
        return day == next ? DayState.AVAILABLE : DayState.LOCKED;
    }
}
