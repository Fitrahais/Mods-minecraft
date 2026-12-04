package dev.neonedge.test;

import dev.neonedge.core.gui.Canvas;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/** Perender perkiraan untuk memeriksa layout; font asli game berbeda. */
final class AwtCanvas implements Canvas {
    private static final int SCALE = 3;
    final BufferedImage image;
    private final Graphics2D g;
    private final Deque<Shape> clips = new ArrayDeque<>();

    AwtCanvas(int width, int height) {
        image = new BufferedImage(width * SCALE, height * SCALE, BufferedImage.TYPE_INT_RGB);
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.scale(SCALE, SCALE);
        // Latar tiruan di belakang menu.
        for (int y = 0; y < height; y += 8) {
            for (int x = 0; x < width; x += 8) {
                g.setColor(y > height * 0.6 ? new Color(60, 90 + (x + y) % 40, 45) : new Color(110, 150, 200));
                g.fillRect(x, y, 8, 8);
            }
        }
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        g.setColor(new Color(argb, true));
        g.fillRect(Math.min(x1, x2), Math.min(y1, y2), Math.abs(x2 - x1), Math.abs(y2 - y1));
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        g.setColor(new Color(argb, true));
        g.setFont(new Font("DejaVu Sans Mono", Font.PLAIN, 10));
        g.drawString(text, x, y + 8);
    }

    @Override
    public int textWidth(String text) {
        return text.length() * 6;
    }

    @Override
    public void pushClip(int x1, int y1, int x2, int y2) {
        clips.push(g.getClip() == null ? new java.awt.Rectangle(0, 0, image.getWidth(), image.getHeight()) : g.getClip());
        g.clipRect(x1, y1, x2 - x1, y2 - y1);
    }

    @Override
    public void popClip() {
        g.setClip(clips.pop());
    }

    int openClips() {
        return clips.size();
    }
}
