package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;

import java.util.function.Consumer;

public final class TextField extends Widget {
    /** Pengelola fokus keyboard, disediakan GUI. */
    public interface Focus {
        boolean isFocused(String id);

        void focus(String id, String value, Consumer<String> onChange, int maxLength);
    }

    private final Focus focus;
    private final String label;
    private final String value;
    private final Consumer<String> set;
    private final int maxLength;

    public TextField(Focus focus, String label, String value, Consumer<String> set, int maxLength) {
        this.focus = focus;
        this.label = label;
        this.value = value;
        this.set = set;
        this.maxLength = maxLength;
    }

    @Override
    public int height(Ui ui, int width) {
        return 29;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        boolean focused = focus.isFocused(label);
        ui.text(ui.fit(label, width - 4), x + 2, y + 1, Theme.MUTED);
        ui.round(x, y + 11, width, 16, Theme.SURFACE);
        if (focused) ui.outline(x, y + 11, width, 16, ui.accentArgb());
        String shown = value;
        // Tampilkan bagian akhir teks bila terlalu panjang.
        while (!shown.isEmpty() && ui.width(shown) > width - 16) shown = shown.substring(1);
        ui.text(shown, x + 5, y + 15, Theme.TEXT);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            ui.rect(x + 6 + ui.width(shown), y + 14, 1, 10, ui.accentArgb());
        }
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY < y + 11 || mouseY >= y + 27) return null;
        focus.focus(label, value, set, maxLength);
        return Drag.NONE;
    }

    @Override
    public String searchText() {
        return label;
    }
}
