package dev.neonedge.core.config;

/** Preset grafis: pengali jumlah partikel, batas partikel per tick, dan jarak tampil. */
public enum GraphicsPreset {
    LOW("Low", 0.35f, 80, 32),
    MEDIUM("Medium", 0.7f, 200, 48),
    HIGH("High", 1.0f, 450, 72),
    CUSTOM("Custom", 1.0f, 200, 48);

    public final String label;
    public final float density;
    public final int budgetPerTick;
    public final int maxDistance;

    GraphicsPreset(String label, float density, int budgetPerTick, int maxDistance) {
        this.label = label;
        this.density = density;
        this.budgetPerTick = budgetPerTick;
        this.maxDistance = maxDistance;
    }
}
