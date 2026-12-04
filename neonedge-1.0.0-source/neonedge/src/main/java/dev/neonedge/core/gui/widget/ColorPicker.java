package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;
import dev.neonedge.core.texture.Colors;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Pemilih warna: bar hue, bar saturasi, bar terang, dan preset. */
public final class ColorPicker extends Widget {
    private static final int[] PRESETS = {
            0xFFFFFF, 0xFF3355, 0xFF8A2A, 0xFFD93D, 0x4DFF88, 0x35E0D0, 0x4DA6FF, 0x7C5CFF, 0xFF2BD6};

    private final String label;
    private final Supplier<Integer> get;
    private final Consumer<Integer> set;

    public ColorPicker(String label, Supplier<Integer> get, Consumer<Integer> set) {
        this.label = label;
        this.get = get;
        this.set = set;
    }

    @Override
    public int height(Ui ui, int width) {
        return 55;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        int color = get.get();
        ui.round(x, y, width, 53, Theme.SURFACE);
        String hex = String.format("#%06X", color);
        ui.text(ui.fit(label, width - ui.width(hex) - 30), x + 5, y + 4, Theme.TEXT);
        ui.text(hex, x + width - 19 - ui.width(hex), y + 4, Theme.MUTED);
        ui.round(x + width - 15, y + 3, 10, 10, 0xFF000000 | color);

        float[] hsv = Colors.toHsv(color);
        int bar = width - 10;
        for (int i = 0; i < bar; i += 2) {
            float t = i / (float) bar;
            int w = Math.min(2, bar - i);
            ui.rect(x + 5 + i, y + 17, w, 6, 0xFF000000 | Colors.hsv(t, 1f, 1f));
            ui.rect(x + 5 + i, y + 26, w, 4, 0xFF000000 | Colors.hsv(hsv[0], t, Math.max(0.35f, hsv[2])));
            ui.rect(x + 5 + i, y + 33, w, 4, 0xFF000000 | Colors.hsv(hsv[0], hsv[1], t));
        }
        marker(ui, x + 5 + Math.round(hsv[0] * (bar - 1)), y + 16, 8);
        marker(ui, x + 5 + Math.round(hsv[1] * (bar - 1)), y + 25, 6);
        marker(ui, x + 5 + Math.round(hsv[2] * (bar - 1)), y + 32, 6);
        for (int i = 0; i < PRESETS.length; i++) {
            int px = x + 5 + i * bar / PRESETS.length;
            ui.round(px, y + 41, bar / PRESETS.length - 2, 8, 0xFF000000 | PRESETS[i]);
        }
    }

    private static void marker(Ui ui, int x, int y, int h) {
        ui.rect(x - 1, y, 3, h, 0xFF000000);
        ui.rect(x, y, 1, h, 0xFFFFFFFF);
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        int bar = width - 10;
        double rel = mouseY - y;
        if (rel >= 41 && rel < 50) {
            int i = (int) ((mouseX - x - 5) * PRESETS.length / bar);
            if (i >= 0 && i < PRESETS.length) set.accept(PRESETS[i]);
            return Drag.NONE;
        }
        final int channel;
        if (rel >= 15 && rel < 24) channel = 0;
        else if (rel >= 24 && rel < 31) channel = 1;
        else if (rel >= 31 && rel < 39) channel = 2;
        else return null;
        // HSV disimpan selama drag agar hue tidak hilang saat saturasi/terang nol.
        float[] hsv = Colors.toHsv(get.get());
        Drag drag = (mx, my) -> {
            hsv[channel] = (float) Math.max(0, Math.min(channel == 0 ? 0.999 : 1, (mx - x - 5) / (bar - 1)));
            set.accept(Colors.hsv(hsv[0], hsv[1], hsv[2]));
        };
        drag.move(mouseX, mouseY);
        return drag;
    }

    @Override
    public String searchText() {
        return label + " warna color";
    }
}
