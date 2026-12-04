package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public final class Dropdown<T> extends Widget {
    /** Dipanggil saat dropdown diklik; GUI menampilkan daftar pilihan sebagai popup. */
    public interface Opener {
        void open(List<String> options, int selected, Consumer<Integer> onSelect, int x, int y, int width);
    }

    private final String label;
    private final List<T> options;
    private final Function<T, String> name;
    private final T current;
    private final Consumer<T> set;
    private final Opener opener;

    public Dropdown(Opener opener, String label, List<T> options, Function<T, String> name, T current, Consumer<T> set) {
        this.opener = opener;
        this.label = label;
        this.options = options;
        this.name = name;
        this.current = current;
        this.set = set;
    }

    @Override
    public int height(Ui ui, int width) {
        return 29;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        ui.text(ui.fit(label, width - 4), x + 2, y + 1, Theme.MUTED);
        boolean hover = ui.hover(x, y + 11, width, 16);
        ui.round(x, y + 11, width, 16, hover ? Theme.SURFACE_HOVER : Theme.SURFACE);
        String value = current == null ? "-" : name.apply(current);
        ui.text(ui.fit(value, width - 18), x + 5, y + 15, Theme.TEXT);
        // Panah bawah.
        for (int i = 0; i < 3; i++) ui.rect(x + width - 11 + i, y + 17 + i, 5 - i * 2, 1, ui.accentArgb());
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY < y + 11 || mouseY >= y + 27 || options.isEmpty()) return null;
        List<String> names = options.stream().map(name).toList();
        opener.open(names, options.indexOf(current), i -> set.accept(options.get(i)), x, y + 28, width);
        return Drag.NONE;
    }

    @Override
    public String searchText() {
        return label;
    }
}
