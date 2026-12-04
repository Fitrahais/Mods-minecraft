package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Ui;

/** Satu baris pada kolom GUI. Widget dibuat ulang tiap frame dan membaca state langsung dari config. */
public abstract class Widget {
    /** Aksi lanjutan saat mouse ditahan. */
    public interface Drag {
        Drag NONE = (x, y) -> {
        };

        void move(double mouseX, double mouseY);
    }

    public abstract int height(Ui ui, int width);

    public abstract void draw(Ui ui, int x, int y, int width);

    /** Mengembalikan null bila klik tidak ditangani. */
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        return null;
    }

    /** Teks yang dicocokkan dengan search bar; null untuk dekorasi. */
    public String searchText() {
        return null;
    }

    /** True untuk judul bagian: disembunyikan bila tidak ada isi yang cocok. */
    public boolean isHeader() {
        return false;
    }
}
