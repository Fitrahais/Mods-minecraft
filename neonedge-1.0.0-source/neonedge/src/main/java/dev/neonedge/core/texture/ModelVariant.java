package dev.neonedge.core.texture;

public enum ModelVariant {
    DEFAULT("Default"),
    SHORT_BLADE("Sword pendek"),
    LONG_BLADE("Sword panjang"),
    CUSTOM_LENGTH("Panjang bebas"),
    CRYSTAL_3D("Crystal 3D");

    public final String label;

    ModelVariant(String label) {
        this.label = label;
    }

    /** Faktor skala model sword; {@code custom} dipakai untuk CUSTOM_LENGTH. */
    public float bladeScale(float custom) {
        return switch (this) {
            case SHORT_BLADE -> 0.72f;
            case LONG_BLADE -> 1.35f;
            case CUSTOM_LENGTH -> custom;
            default -> 1f;
        };
    }
}
