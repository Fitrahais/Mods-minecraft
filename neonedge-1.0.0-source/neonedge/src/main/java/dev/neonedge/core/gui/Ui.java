package dev.neonedge.core.gui;

import dev.neonedge.core.texture.Colors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Konteks gambar per frame beserta state animasi yang bertahan antar frame. */
public final class Ui {
    private final Map<String, Float> animations = new HashMap<>();
    public Canvas canvas;
    public int mouseX;
    public int mouseY;
    /** Detik sejak frame sebelumnya. */
    public float delta;
    /** Warna accent frame ini (RGB). */
    public int accent;
    public boolean animate = true;
    /** True bila mouse berada di area kolom yang sedang digambar. */
    public boolean hoverAllowed = true;

    /** Nilai yang bergerak halus menuju {@code target}. */
    public float anim(String key, float target) {
        Float current = animations.get(key);
        if (current == null || !animate) {
            animations.put(key, target);
            return target;
        }
        float next = current + (target - current) * Math.min(1f, delta * 14f);
        if (Math.abs(next - target) < 0.002f) next = target;
        animations.put(key, next);
        return next;
    }

    public boolean hover(int x, int y, int w, int h) {
        return hoverAllowed && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public void rect(int x, int y, int w, int h, int argb) {
        canvas.fill(x, y, x + w, y + h, argb);
    }

    /** Persegi dengan sudut terpotong 1px. */
    public void round(int x, int y, int w, int h, int argb) {
        if (w < 3 || h < 3) {
            rect(x, y, w, h, argb);
            return;
        }
        canvas.fill(x + 1, y, x + w - 1, y + 1, argb);
        canvas.fill(x, y + 1, x + w, y + h - 1, argb);
        canvas.fill(x + 1, y + h - 1, x + w - 1, y + h, argb);
    }

    public void outline(int x, int y, int w, int h, int argb) {
        rect(x, y, w, 1, argb);
        rect(x, y + h - 1, w, 1, argb);
        rect(x, y + 1, 1, h - 2, argb);
        rect(x + w - 1, y + 1, 1, h - 2, argb);
    }

    public void text(String text, int x, int y, int argb) {
        canvas.text(text, x, y, argb);
    }

    public int width(String text) {
        return canvas.textWidth(text);
    }

    /** Memotong teks dengan elipsis agar muat. */
    public String fit(String text, int maxWidth) {
        if (width(text) <= maxWidth) return text;
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + "..") > maxWidth) end--;
        return text.substring(0, end) + "..";
    }

    public List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (width(candidate) > maxWidth && !line.isEmpty()) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            lines.add(fit(line.toString(), maxWidth));
        }
        return lines;
    }

    public int accentArgb() {
        return Colors.alpha(accent, 1f);
    }
}
