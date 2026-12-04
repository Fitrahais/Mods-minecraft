package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.GraphicsPreset;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.ParticleScheduler;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;

import java.util.ArrayList;
import java.util.List;

public final class PerformancePage {
    private PerformancePage() {
    }

    public static List<Column> build(ClientGui g) {
        ModConfig c = g.config();
        List<Widget> left = new ArrayList<>();
        left.add(new Header("Graphics preset"));
        left.add(new Buttons(preset(c, GraphicsPreset.LOW), preset(c, GraphicsPreset.MEDIUM),
                preset(c, GraphicsPreset.HIGH)));
        for (GraphicsPreset p : new GraphicsPreset[]{GraphicsPreset.LOW, GraphicsPreset.MEDIUM, GraphicsPreset.HIGH}) {
            left.add(new Note(p.label + ": " + Math.round(p.density * 100) + "% partikel, maks "
                    + p.budgetPerTick + "/tick, jarak " + p.maxDistance + " blok"));
        }
        left.add(new Header("Hemat performa"));
        left.add(new Toggle("Animasi menu", () -> c.general.animations, v -> c.general.animations = v));
        left.add(new Toggle("HUD", () -> c.hud.enabled, v -> c.hud.enabled = v));
        left.add(new Toggle("Jejak trident", () -> c.particles.tridentTrail, v -> c.particles.tridentTrail = v));
        left.add(new Dropdown<>(g, "Posisi HUD", List.of(ModConfig.HudCorner.values()), v -> v.label, c.hud.corner,
                v -> c.hud.corner = v));

        ParticleScheduler s = g.host().engine().scheduler();
        List<Widget> right = new ArrayList<>();
        right.add(new Header("Partikel (live)"));
        right.add(new Note("Aktif sekarang: preset " + c.particles.preset.label
                + "\nBatas per tick: " + c.effectiveBudget()
                + "\nMuncul tick terakhir: " + s.lastEmitted()
                + "\nDalam antrian: " + s.queued()
                + "\nDibuang karena batas: " + s.totalDropped(), 0xFFE8EAF6));
        right.add(new Header("Kompatibilitas"));
        right.add(new Note("Texture memakai resource pack vanilla dan efek memakai partikel vanilla, "
                + "jadi tidak ada pipeline render khusus yang bisa bentrok dengan Sodium."));
        right.add(new Note("Saat tidak ada efek, mod hanya memeriksa status entitas 20x per detik."));
        right.add(new Note("Texture besar dan animasi memperlama reload resource. Pakai 64px atau lebih kecil."));

        return List.of(new Column("perf.left", 1, true, left), new Column("perf.right", 1, true, right));
    }

    private static Buttons.Button preset(ModConfig c, GraphicsPreset p) {
        return new Buttons.Button(p.label, () -> c.particles.preset = p, c.particles.preset == p);
    }
}
