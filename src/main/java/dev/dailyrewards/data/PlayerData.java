package dev.dailyrewards.data;

/**
 * Состояние игрока.
 *
 * @param lastClaimDay день последнего получения награды (LocalDate#toEpochDay), или {@link #NEVER}
 * @param streak       сколько дней подряд игрок забирал награду
 */
public record PlayerData(long lastClaimDay, int streak) {

    public static final long NEVER = Long.MIN_VALUE;
    public static final PlayerData EMPTY = new PlayerData(NEVER, 0);

    public boolean hasClaimedEver() {
        return lastClaimDay != NEVER;
    }
}
