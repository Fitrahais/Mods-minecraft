package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;
import dev.neonedge.core.texture.Colors;

import java.util.function.BooleanSupplier;

/** Baris yang bisa dipilih, opsional dengan tombol toggle di kanan. */
public final class ListEntry extends Widget {
    private final String label;
    private final String keywords;
    private final boolean selected;
    private final Runnable onSelect;
    private final BooleanSupplier enabled;
    private final Runnable onToggle;

    public ListEntry(String label, String keywords, boolean selected, Runnable onSelect,
                     BooleanSupplier enabled, Runnable onToggle) {
        this.label = label;
        this.keywords = keywords;
        this.selected = selected;
        this.onSelect = onSelect;
        this.enabled = enabled;
        this.onToggle = onToggle;
    }

    @Override
    public int height(Ui ui, int width) {
        return 17;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        boolean hover = ui.hover(x, y, width, 15);
        int base = hover ? Theme.SURFACE_HOVER : Theme.SURFACE;
        ui.round(x, y, width, 15, selected ? 0xFF000000 | Colors.mix(base, ui.accent, 0.25f) : base);
        if (selected) ui.rect(x, y + 1, 2, 13, ui.accentArgb());
        ui.text(ui.fit(label, width - (enabled == null ? 10 : 33)), x + 6, y + 4, Theme.TEXT);
        if (enabled != null) Toggle.drawSwitch(ui, "entry:" + label, x + width - 24, y + 4, enabled.getAsBoolean());
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY >= y + 15) return null;
        if (onToggle != null && mouseX >= x + width - 28) onToggle.run();
        else onSelect.run();
        return Drag.NONE;
    }

    @Override
    public String searchText() {
        return label + " " + keywords;
    }
}
