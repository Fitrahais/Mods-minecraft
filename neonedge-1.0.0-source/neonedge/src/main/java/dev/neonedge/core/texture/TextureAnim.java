package dev.neonedge.core.texture;

public enum TextureAnim {
    NONE("Tanpa animasi"),
    PULSE("Pulse"),
    RAINBOW("Rainbow"),
    SHIMMER("Shimmer");

    public final String label;

    TextureAnim(String label) {
        this.label = label;
    }
}
