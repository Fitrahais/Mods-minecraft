package dev.neonedge.core.texture;

/** Gambar ARGB sederhana tanpa ketergantungan pada Minecraft. */
public final class Pixels {
    public final int width;
    public final int height;
    public final int[] argb;

    public Pixels(int width, int height) {
        this(width, height, new int[width * height]);
    }

    public Pixels(int width, int height, int[] argb) {
        if (width <= 0 || height <= 0 || argb.length != width * height) {
            throw new IllegalArgumentException("Ukuran gambar tidak valid: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.argb = argb;
    }

    public int get(int x, int y) {
        return argb[y * width + x];
    }

    public void set(int x, int y, int color) {
        argb[y * width + x] = color;
    }

    public Pixels copy() {
        return new Pixels(width, height, argb.clone());
    }

    /** Satu frame persegi dari strip animasi vertikal. */
    public Pixels frame(int index, int frameHeight) {
        int[] out = new int[width * frameHeight];
        System.arraycopy(argb, index * frameHeight * width, out, 0, out.length);
        return new Pixels(width, frameHeight, out);
    }

    /** Memperkecil (nearest neighbour) agar sisi terpanjang tidak melebihi {@code max}. */
    public Pixels fit(int max) {
        int longest = Math.max(width, height);
        if (longest <= max) return this;
        int w = Math.max(1, width * max / longest);
        int h = Math.max(1, height * max / longest);
        Pixels out = new Pixels(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                out.set(x, y, get(x * width / w, y * height / h));
            }
        }
        return out;
    }
}
