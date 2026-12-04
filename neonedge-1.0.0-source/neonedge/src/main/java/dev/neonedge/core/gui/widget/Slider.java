package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Slider extends Widget {
    private final String label;
    private final float min;
    private final float max;
    private final float step;
    private final Supplier<Float> get;
    private final Consumer<Float> set;
    private final Function<Float, String> format;

    public Slider(String label, float min, float max, float step, Supplier<Float> get, Consumer<Float> set,
                  Function<Float, String> format) {
        this.label = label;
        this.min = min;
        this.max = max;
        this.step = step;
        this.get = get;
        this.set = set;
        this.format = format;
    }

    public static Function<Float, String> percent() {
        return v -> Math.round(v * 100) + "%";
    }

    public static Function<Float, String> times() {
        return v -> String.format(Locale.ROOT, "%.2fx", v);
    }

    @Override
    public int height(Ui ui, int width) {
        return 25;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        boolean hover = ui.hover(x, y, width, 23);
        ui.round(x, y, width, 23, hover ? Theme.SURFACE_HOVER : Theme.SURFACE);
        String value = format.apply(get.get());
        ui.text(ui.fit(label, width - ui.width(value) - 16), x + 5, y + 3, Theme.TEXT);
        ui.text(value, x + width - 5 - ui.width(value), y + 3, Theme.MUTED);
        int bar = width - 12;
        float t = Math.max(0f, Math.min(1f, (get.get() - min) / (max - min)));
        ui.rect(x + 6, y + 16, bar, 2, Theme.TRACK);
        ui.rect(x + 6, y + 16, Math.round(bar * t), 2, ui.accentArgb());
        ui.round(x + 4 + Math.round(bar * t), y + 14, 5, 6, Theme.KNOB);
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY >= y + 23) return null;
        Drag drag = (mx, my) -> {
            float t = (float) Math.max(0, Math.min(1, (mx - (x + 6)) / (width - 12)));
            float value = min + Math.round(t * (max - min) / step) * step;
            set.accept(Math.max(min, Math.min(max, value)));
        };
        drag.move(mouseX, mouseY);
        return drag;
    }

    @Override
    public String searchText() {
        return label;
    }
}
