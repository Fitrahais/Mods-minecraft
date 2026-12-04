package dev.neonedge.core.gui;

/** Operasi gambar minimum yang dibutuhkan GUI. Warna berformat ARGB. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int argb);

    void text(String text, int x, int y, int argb);

    int textWidth(String text);

    void pushClip(int x1, int y1, int x2, int y2);

    void popClip();
}
