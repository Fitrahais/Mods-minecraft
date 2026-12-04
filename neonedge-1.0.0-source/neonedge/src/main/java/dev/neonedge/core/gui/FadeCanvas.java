package dev.neonedge.core.gui;

/** Membungkus canvas lain dan mengalikan alpha, untuk animasi transisi. */
final class FadeCanvas implements Canvas {
    private final Canvas inner;
    private final float alpha;

    FadeCanvas(Canvas inner, float alpha) {
        this.inner = inner;
        this.alpha = alpha;
    }

    private int fade(int argb) {
        int a = Math.round((argb >>> 24) * alpha);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        int c = fade(argb);
        if (c >>> 24 != 0) inner.fill(x1, y1, x2, y2, c);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        int c = fade(argb);
        // Minecraft menganggap alpha sangat kecil sebagai opaque, jadi dilewati.
        if (c >>> 24 > 8) inner.text(text, x, y, c);
    }

    @Override
    public int textWidth(String text) {
        return inner.textWidth(text);
    }

    @Override
    public void pushClip(int x1, int y1, int x2, int y2) {
        inner.pushClip(x1, y1, x2, y2);
    }

    @Override
    public void popClip() {
        inner.popClip();
    }
}
