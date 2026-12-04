package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;
import dev.neonedge.core.texture.Colors;

import java.util.List;

/** Satu atau lebih tombol dalam satu baris. */
public final class Buttons extends Widget {
    public record Button(String label, Runnable action, boolean highlighted) {
    }

    private final List<Button> buttons;

    public Buttons(Button... buttons) {
        this.buttons = List.of(buttons);
    }

    public static Button of(String label, Runnable action) {
        return new Button(label, action, false);
    }

    public static Button primary(String label, Runnable action) {
        return new Button(label, action, true);
    }

    @Override
    public int height(Ui ui, int width) {
        return 20;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        int n = buttons.size();
        for (int i = 0; i < n; i++) {
            Button b = buttons.get(i);
            int bx = x + i * (width + 3) / n;
            int bw = (i + 1) * (width + 3) / n - i * (width + 3) / n - 3;
            float hover = ui.anim("button:" + b.label(), ui.hover(bx, y, bw, 17) ? 1f : 0f);
            int base = b.highlighted() ? Colors.mix(Theme.SURFACE, ui.accent, 0.35f) : Theme.SURFACE & 0xFFFFFF;
            ui.round(bx, y, bw, 17, 0xFF000000 | Colors.mix(base, ui.accent, hover * 0.3f));
            if (b.highlighted()) ui.rect(bx + 1, y + 16, bw - 2, 1, ui.accentArgb());
            String text = ui.fit(b.label(), bw - 4);
            ui.text(text, bx + (bw - ui.width(text)) / 2, y + 5, Theme.TEXT);
        }
    }

    @Override
    public Drag click(double mouseX, double mouseY, int x, int y, int width) {
        if (mouseY >= y + 17) return null;
        int n = buttons.size();
        for (int i = 0; i < n; i++) {
            int bx = x + i * (width + 3) / n;
            int end = x + (i + 1) * (width + 3) / n - 3;
            if (mouseX >= bx && mouseX < end) {
                buttons.get(i).action().run();
                return Drag.NONE;
            }
        }
        return null;
    }

    @Override
    public String searchText() {
        StringBuilder sb = new StringBuilder();
        for (Button b : buttons) sb.append(b.label()).append(' ');
        return sb.toString().trim();
    }
}
