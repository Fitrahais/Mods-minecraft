package dev.neonedge.core.effect;

/** Kill counter, combo (kill beruntun dalam jendela waktu), dan killstreak. */
public final class ComboTracker {
    private long lastKillTick = Long.MIN_VALUE;
    private int combo;
    private int streak;
    private int sessionKills;
    private int totalKills;
    private int bestCombo;

    public ComboTracker(int totalKills, int bestCombo) {
        this.totalKills = Math.max(0, totalKills);
        this.bestCombo = Math.max(0, bestCombo);
    }

    /** Mencatat kill dan mengembalikan combo saat ini (mulai dari 1). */
    public int kill(long tick, int windowTicks) {
        boolean chained = lastKillTick != Long.MIN_VALUE && tick - lastKillTick <= windowTicks;
        combo = chained ? combo + 1 : 1;
        lastKillTick = tick;
        streak++;
        sessionKills++;
        totalKills++;
        bestCombo = Math.max(bestCombo, combo);
        return combo;
    }

    /** Dipanggil saat pemain sendiri mati. */
    public void died() {
        combo = 0;
        streak = 0;
        lastKillTick = Long.MIN_VALUE;
    }

    /** Dipanggil saat keluar dari server/dunia. */
    public void disconnect() {
        died();
    }

    public void resetStats() {
        died();
        sessionKills = 0;
        totalKills = 0;
        bestCombo = 0;
    }

    public int activeCombo(long tick, int windowTicks) {
        return lastKillTick != Long.MIN_VALUE && tick - lastKillTick <= windowTicks ? combo : 0;
    }

    public int streak() { return streak; }
    public int sessionKills() { return sessionKills; }
    public int totalKills() { return totalKills; }
    public int bestCombo() { return bestCombo; }

    public static String comboName(int combo) {
        return switch (combo) {
            case 0, 1 -> "KILL";
            case 2 -> "DOUBLE KILL";
            case 3 -> "TRIPLE KILL";
            case 4 -> "QUADRA KILL";
            case 5 -> "PENTA KILL";
            default -> "RAMPAGE x" + combo;
        };
    }
}
