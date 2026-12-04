package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;

public final class Header extends Widget {
    private final String text;

    public Header(String text) {
        this.text = text;
    }

    @Override
    public int height(Ui ui, int width) {
        return 15;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        String label = ui.fit(text.toUpperCase(java.util.Locale.ROOT), width - 4);
        ui.text(label, x + 1, y + 3, ui.accentArgb());
        int start = x + ui.width(label) + 7;
        if (start < x + width) ui.rect(start, y + 7, x + width - start, 1, Theme.BORDER);
    }

    @Override
    public boolean isHeader() {
        return true;
    }
}
