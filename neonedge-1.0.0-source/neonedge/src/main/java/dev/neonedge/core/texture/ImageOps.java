package dev.neonedge.core.texture;

/** Operasi warna: filter pack bawaan, tint, glow, dan frame animasi. */
public final class ImageOps {
    private ImageOps() {
    }

    /** Menerapkan style ke satu frame. */
    public static Pixels style(Pixels src, TextureStyle style, int accent) {
        return switch (style) {
            case VANILLA -> src.copy();
            case NEON -> gradient(src, 0x12002E, 0xFF2BD6, 0x7DF9FF, 0x39F6FF);
            case FROST -> gradient(src, 0x0B2A4A, 0x59B7E8, 0xF2FDFF, 0xBFEFFF);
            case CRIMSON -> gradient(src, 0x1A0005, 0xC4102E, 0xFF9A7A, 0);
            case VOID -> gradient(src, 0x050208, 0x3A1466, 0xB070FF, 0x9B4DFF);
            case GOLD -> gradient(src, 0x3A1F00, 0xE0A100, 0xFFF4B0, 0);
            case FUTURISTIC -> futuristic(src, accent);
            case RUNIC -> runic(src, accent);
        };
    }

    /** Memetakan kecerahan ke gradasi tiga warna; {@code edge} != 0 memberi garis tepi. */
    private static Pixels gradient(Pixels src, int dark, int mid, int light, int edge) {
        Pixels out = new Pixels(src.width, src.height);
        for (int y = 0; y < src.height; y++) {
            for (int x = 0; x < src.width; x++) {
                int c = src.get(x, y);
                int a = c >>> 24;
                if (a == 0) continue;
                float l = luminance(c);
                int rgb = l < 0.5f ? Colors.mix(dark, mid, l * 2f) : Colors.mix(mid, light, (l - 0.5f) * 2f);
                if (edge != 0 && isEdge(src, x, y)) rgb = Colors.mix(rgb, edge, 0.65f);
                out.set(x, y, (a << 24) | rgb);
            }
        }
        return out;
    }

    /** Logam gelap dengan tepi bercahaya dan garis sirkuit. */
    private static Pixels futuristic(Pixels src, int accent) {
        Pixels out = new Pixels(src.width, src.height);
        int cell = Math.max(1, src.width / 16);
        for (int y = 0; y < src.height; y++) {
            for (int x = 0; x < src.width; x++) {
                int c = src.get(x, y);
                int a = c >>> 24;
                if (a == 0) continue;
                float l = luminance(c);
                int rgb = Colors.mix(0x0C1018, 0x8A97AD, l);
                int diagonal = (x / cell + y / cell) % 5;
                if (isEdge(src, x, y)) {
                    rgb = Colors.mix(rgb, accent, 0.9f);
                } else if (diagonal == 0) {
                    rgb = Colors.mix(accent, 0xFFFFFF, l * 0.5f);
                }
                out.set(x, y, (a << 24) | rgb);
            }
        }
        return out;
    }

    /** Batu gelap dengan pola rune berwarna accent. */
    private static Pixels runic(Pixels src, int accent) {
        Pixels out = new Pixels(src.width, src.height);
        int cell = Math.max(1, src.width / 16);
        // Pola 8x8 yang diulang.
        String[] rune = {
                "........",
                ".##..#..",
                ".#...##.",
                ".###.#..",
                "...#....",
                ".#.#.##.",
                ".###..#.",
                "........"};
        for (int y = 0; y < src.height; y++) {
            for (int x = 0; x < src.width; x++) {
                int c = src.get(x, y);
                int a = c >>> 24;
                if (a == 0) continue;
                float l = luminance(c);
                int rgb = Colors.mix(0x07060C, 0x4C4660, l);
                if (rune[(y / cell) % 8].charAt((x / cell) % 8) == '#') {
                    rgb = Colors.mix(accent, 0xFFFFFF, l * 0.35f);
                }
                out.set(x, y, (a << 24) | rgb);
            }
        }
        return out;
    }

    /** Mencampur warna tint dengan tetap mempertahankan terang-gelap asli. */
    public static Pixels tint(Pixels src, int color, float strength) {
        if (strength <= 0f) return src;
        Pixels out = src.copy();
        for (int i = 0; i < out.argb.length; i++) {
            int c = out.argb[i];
            if (c >>> 24 == 0) continue;
            float l = luminance(c);
            int shaded = l < 0.6f ? Colors.mix(0x000000, color, l / 0.6f) : Colors.mix(color, 0xFFFFFF, (l - 0.6f) / 0.4f);
            out.argb[i] = (c & 0xFF000000) | Colors.mix(c & 0xFFFFFF, shaded, strength);
        }
        return out;
    }

    /** Garis luar semi-transparan di sekitar sprite (hanya piksel yang sebelumnya kosong). */
    public static Pixels outlineGlow(Pixels src, int color) {
        Pixels out = src.copy();
        for (int y = 0; y < src.height; y++) {
            for (int x = 0; x < src.width; x++) {
                if (src.get(x, y) >>> 24 != 0) continue;
                if (opaque(src, x - 1, y) || opaque(src, x + 1, y) || opaque(src, x, y - 1) || opaque(src, x, y + 1)) {
                    out.set(x, y, 0xB0000000 | (color & 0xFFFFFF));
                }
            }
        }
        return out;
    }

    /**
     * Frame animasi ke-{@code phase} (0..1) dari satu frame dasar.
     */
    public static Pixels animate(Pixels src, TextureAnim anim, float phase, int accent) {
        if (anim == TextureAnim.NONE) return src;
        Pixels out = src.copy();
        for (int y = 0; y < src.height; y++) {
            for (int x = 0; x < src.width; x++) {
                int c = src.get(x, y);
                if (c >>> 24 == 0) continue;
                int rgb = c & 0xFFFFFF;
                switch (anim) {
                    case PULSE -> {
                        float k = (float) (0.5 - 0.5 * Math.cos(phase * Math.PI * 2));
                        rgb = Colors.mix(rgb, Colors.mix(accent, 0xFFFFFF, 0.35f), k * 0.65f);
                    }
                    case RAINBOW -> {
                        float diagonal = (x + y) / (float) (src.width + src.height);
                        int hue = Colors.hsv(phase + diagonal * 0.6f, 0.85f, 1f);
                        rgb = Colors.mix(rgb, Colors.mix(0x000000, hue, 0.35f + 0.65f * luminance(c)), 0.7f);
                    }
                    case SHIMMER -> {
                        float diagonal = (x + y) / (float) (src.width + src.height);
                        float distance = Math.abs(diagonal - (phase * 1.6f - 0.3f));
                        float k = Math.max(0f, 1f - distance / 0.18f);
                        rgb = Colors.mix(rgb, 0xFFFFFF, k * 0.85f);
                    }
                    default -> {
                    }
                }
                out.set(x, y, (c & 0xFF000000) | rgb);
            }
        }
        return out;
    }

    public static float luminance(int argb) {
        return (0.299f * ((argb >> 16) & 255) + 0.587f * ((argb >> 8) & 255) + 0.114f * (argb & 255)) / 255f;
    }

    private static boolean opaque(Pixels p, int x, int y) {
        return x >= 0 && y >= 0 && x < p.width && y < p.height && (p.get(x, y) >>> 24) > 32;
    }

    private static boolean isEdge(Pixels p, int x, int y) {
        // Hanya batas dengan piksel transparan; tepi gambar penuh (block) tidak dihitung.
        return transparentInside(p, x - 1, y) || transparentInside(p, x + 1, y)
                || transparentInside(p, x, y - 1) || transparentInside(p, x, y + 1);
    }

    private static boolean transparentInside(Pixels p, int x, int y) {
        return x >= 0 && y >= 0 && x < p.width && y < p.height && (p.get(x, y) >>> 24) <= 32;
    }
}
