package dev.neonedge.core.texture;

/** Pack bawaan berupa filter yang diterapkan ke texture vanilla, sehingga layout selalu pas. */
public enum TextureStyle {
    VANILLA("Vanilla"),
    NEON("Neon"),
    FROST("Frost"),
    CRIMSON("Crimson"),
    VOID("Void"),
    GOLD("Gold"),
    FUTURISTIC("Futuristic"),
    RUNIC("Runic");

    public final String label;

    TextureStyle(String label) {
        this.label = label;
    }
}
