package dev.neonedge.core.texture;

/** Animasi visual saat senjata diayunkan (hanya tampilan first-person). */
public enum UseAnimation {
    NONE("Vanilla"),
    SPIN("Spin"),
    SLASH("Slash"),
    THRUST("Thrust"),
    PULSE("Pulse");

    public final String label;

    UseAnimation(String label) {
        this.label = label;
    }

    /** Transformasi tambahan: translasi (blok), rotasi (derajat), dan skala. */
    public record Transform(float x, float y, float z, float rotX, float rotY, float rotZ, float scale) {
        public static final Transform IDENTITY = new Transform(0, 0, 0, 0, 0, 0, 1);
    }

    /**
     * @param progress progres ayunan 0..1 (0 = diam)
     * @param leftHand true bila item dirender di tangan kiri
     */
    public Transform at(float progress, boolean leftHand) {
        if (progress <= 0f || progress >= 1f) return Transform.IDENTITY;
        float wave = (float) Math.sin(progress * Math.PI);
        float side = leftHand ? -1f : 1f;
        return switch (this) {
            case NONE -> Transform.IDENTITY;
            case SPIN -> new Transform(0, 0, 0, 0, side * 360f * progress, 0, 1);
            case SLASH -> new Transform(-side * 0.18f * wave, 0.05f * wave, 0, 0, 0, side * 55f * wave, 1);
            case THRUST -> new Transform(0, 0, -0.45f * wave, -12f * wave, 0, 0, 1);
            case PULSE -> new Transform(0, 0, 0, 0, 0, 0, 1f + 0.3f * wave);
        };
    }
}
