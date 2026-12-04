package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;

import java.util.List;

/** Teks informasi yang dibungkus otomatis. */
public final class Note extends Widget {
    private final String text;
    private final int color;

    public Note(String text) {
        this(text, Theme.MUTED);
    }

    public Note(String text, int color) {
        this.text = text;
        this.color = color;
    }

    @Override
    public int height(Ui ui, int width) {
        return ui.wrap(text, width - 4).size() * 10 + 3;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        List<String> lines = ui.wrap(text, width - 4);
        for (int i = 0; i < lines.size(); i++) ui.text(lines.get(i), x + 2, y + 2 + i * 10, color);
    }
}
