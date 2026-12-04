package dev.neonedge.test;

import dev.neonedge.core.gui.Canvas;

/** Canvas tanpa output untuk tes input acak; hanya memeriksa keseimbangan clip. */
final class NullCanvas implements Canvas {
    int openClips;

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
    }

    @Override
    public void text(String text, int x, int y, int argb) {
    }

    @Override
    public int textWidth(String text) {
        return text.length() * 6;
    }

    @Override
    public void pushClip(int x1, int y1, int x2, int y2) {
        openClips++;
    }

    @Override
    public void popClip() {
        openClips--;
        if (openClips < 0) throw new IllegalStateException("popClip berlebih");
    }
}
