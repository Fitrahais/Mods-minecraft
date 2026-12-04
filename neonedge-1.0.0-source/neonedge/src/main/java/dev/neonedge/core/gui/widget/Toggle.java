package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;
import dev.neonedge.core.texture.Colors;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class Toggle extends Widget {
    private final String label;
    private final BooleanSupplier get;
    private final Consumer<Boolean> set;

    public Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        this.label = label;
        this.get = get;
        this.set = set;
    }

    @Override
    public int height(Ui ui, int width) {
        return 18;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        boolean hover = ui.hover(x, y, width, 16);
        ui.round(x, y, width, 16, hover ? Theme.SURFACE_HOVER : Theme.SURFACE);
        ui.text(ui.fit(label, width - 34), x + 5, y + 4, Theme.TEXT);
        drawSwitch(ui, "toggle:" + label, x + width - 25, y + 4, get.getAsBoolean());
    }

    static void drawSwitch(Ui ui, String key, int x, int y, boolean on) {
        float t = ui.anim(key, on ? 1f : 0f);
        int track = 0xFF000000 | Colors.mix(Theme.TRACK, ui.accent, t);
        ui.round(x, y, 20, 8, track);
        int knob = x + 1 + Math.round(t * 12);
        ui.round(knob, y + 1, 6, 6, Theme.KNOB);
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY >= y + 16) return null;
        set.accept(!get.getAsBoolean());
        return Drag.NONE;
    }

    @Override
    public String searchText() {
        return label;
    }
}
