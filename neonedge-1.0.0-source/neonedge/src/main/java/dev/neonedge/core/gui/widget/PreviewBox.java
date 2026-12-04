package dev.neonedge.core.gui.widget;

import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.Ui;
import dev.neonedge.core.texture.Pixels;
import dev.neonedge.core.texture.UseAnimation;

/** Preview texture: sebelum (kiri) dan sesudah (kanan). */
public final class PreviewBox extends Widget {
    private static final int BOX = 56;

    private final Pixels before;
    private final Pixels after;
    private final UseAnimation.Transform transform;
    private final String caption;

    public PreviewBox(Pixels before, Pixels after, UseAnimation.Transform transform, String caption) {
        this.before = before;
        this.after = after;
        this.transform = transform;
        this.caption = caption;
    }

    @Override
    public int height(Ui ui, int width) {
        return BOX + 28;
    }

    @Override
    public void draw(Ui ui, int x, int y, int width) {
        ui.round(x, y, width, BOX + 26, Theme.SURFACE);
        int half = width / 2;
        pane(ui, x + (half - BOX) / 2, y + 4, before, UseAnimation.Transform.IDENTITY, "Asli");
        pane(ui, x + half + (half - BOX) / 2, y + 4, after, transform, "Hasil");
        String text = ui.fit(caption, width - 8);
        ui.text(text, x + (width - ui.width(text)) / 2, y + BOX + 16, Theme.MUTED);
    }

    private void pane(Ui ui, int x, int y, Pixels image, UseAnimation.Transform t, String title) {
        // Latar kotak-kotak untuk area transparan.
        for (int cy = 0; cy < BOX; cy += 7) {
            for (int cx = 0; cx < BOX; cx += 7) {
                ui.rect(x + cx, y + cy, 7, 7, (cx / 7 + cy / 7) % 2 == 0 ? 0xFF262A3B : 0xFF1E2130);
            }
        }
        if (image == null) {
            ui.text("n/a", x + 20, y + 24, Theme.MUTED);
        } else {
            ui.canvas.pushClip(x, y, x + BOX, y + BOX);
            sprite(ui, image, x + BOX / 2f, y + BOX / 2f, 48, t);
            ui.canvas.popClip();
        }
        ui.text(title, x + (BOX - ui.width(title)) / 2, y + BOX + 2, Theme.TEXT);
    }

    /** Menggambar piksel satu per satu; rotasi didekati dengan memindahkan pusat piksel. */
    private static void sprite(Ui ui, Pixels source, float centerX, float centerY, int size, UseAnimation.Transform t) {
        Pixels image = source.fit(64);
        float unit = size / (float) Math.max(image.width, image.height) * t.scale();
        float cos = (float) Math.cos(Math.toRadians(-t.rotZ()));
        float sin = (float) Math.sin(Math.toRadians(-t.rotZ()));
        float squash = (float) Math.cos(Math.toRadians(t.rotY()));
        float ox = centerX + t.x() * size;
        float oy = centerY - t.y() * size + t.z() * size * 0.4f;
        boolean rotated = t.rotZ() != 0;
        int cell = Math.max(1, (int) Math.ceil(unit * (rotated ? 1.3f : 1f)));
        for (int py = 0; py < image.height; py++) {
            for (int px = 0; px < image.width; px++) {
                int color = image.get(px, py);
                if (color >>> 24 == 0) continue;
                float lx = (px - image.width / 2f) * unit * squash;
                float ly = (py - image.height / 2f) * unit;
                float rx = rotated ? lx * cos - ly * sin : lx;
                float ry = rotated ? lx * sin + ly * cos : ly;
                int x1 = Math.round(ox + rx);
                int y1 = Math.round(oy + ry);
                int x2 = rotated || squash != 1 ? x1 + cell : Math.round(ox + rx + unit);
                int y2 = rotated || squash != 1 ? y1 + cell : Math.round(oy + ry + unit);
                ui.canvas.fill(x1, y1, Math.max(x2, x1 + 1), Math.max(y2, y1 + 1), color);
            }
        }
    }
}
