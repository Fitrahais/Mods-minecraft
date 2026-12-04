package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.GraphicsPreset;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.ShapeType;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.ColorPicker;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.Slider;
import dev.neonedge.core.gui.widget.TextField;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;

import java.util.ArrayList;
import java.util.List;

public final class ParticlePage {
    /** Partikel vanilla sederhana (tanpa data tambahan). Id lain bisa diketik manual. */
    private static final List<String> SUGGESTIONS = List.of(
            "minecraft:end_rod", "minecraft:totem_of_undying", "minecraft:firework", "minecraft:heart",
            "minecraft:happy_villager", "minecraft:note", "minecraft:enchant", "minecraft:portal",
            "minecraft:witch", "minecraft:snowflake", "minecraft:cherry_leaves", "minecraft:glow",
            "minecraft:wax_on", "minecraft:sculk_charge_pop", "minecraft:soul", "minecraft:crit",
            "minecraft:enchanted_hit", "minecraft:cloud", "minecraft:lava", "minecraft:ash");

    private ParticlePage() {
    }

    public static List<Column> build(ClientGui g) {
        ModConfig c = g.config();
        ModConfig.Particles p = c.particles;
        List<Widget> left = new ArrayList<>();
        left.add(new Header("Umum"));
        left.add(new Dropdown<>(g, "Preset grafis", List.of(GraphicsPreset.values()), v -> v.label, p.preset,
                v -> p.preset = v));
        // Mengubah angka di bawah otomatis berpindah ke preset Custom.
        left.add(new Slider("Kepadatan partikel", 0.1f, 2f, 0.05f, c::effectiveDensity, v -> {
            toCustom(c);
            p.density = v;
        }, Slider.percent()));
        left.add(new Slider("Batas partikel per tick", 20f, 1000f, 20f, () -> (float) c.effectiveBudget(), v -> {
            toCustom(c);
            p.budgetPerTick = Math.round(v);
        }, v -> String.valueOf(Math.round(v))));
        left.add(new Slider("Jarak tampil efek", 8f, 128f, 4f, () -> (float) c.effectiveDistance(), v -> {
            toCustom(c);
            p.maxDistance = Math.round(v);
        }, v -> Math.round(v) + " blok"));
        left.add(new Slider("Ukuran partikel warna", 0.4f, 2.5f, 0.1f, () -> p.dustSize, v -> p.dustSize = v,
                Slider.times()));
        left.add(new Toggle("Jejak trident dilempar", () -> p.tridentTrail, v -> p.tridentTrail = v));
        left.add(new Note("Jika Particles di Video Settings diset Minimal, game dapat menyembunyikan sebagian efek."));

        ModConfig.EffectSettings custom = c.effect(KillEffectType.CUSTOM);
        List<Widget> right = new ArrayList<>();
        right.add(new Header("Custom particle effect"));
        right.add(new Toggle("Aktifkan custom effect", () -> custom.enabled, v -> custom.enabled = v));
        right.add(new Dropdown<>(g, "Pilih partikel", SUGGESTIONS, v -> v.replace("minecraft:", ""),
                p.customParticle, v -> p.customParticle = v));
        right.add(new TextField(g, "ID partikel (bisa diketik)", p.customParticle, v -> p.customParticle = v, 60));
        right.add(new Dropdown<>(g, "Bentuk", List.of(ShapeType.values()), v -> v.label, p.customShape,
                v -> p.customShape = v));
        right.add(new Slider("Jumlah partikel", 5f, 300f, 5f, () -> (float) p.customCount,
                v -> p.customCount = Math.round(v), v -> String.valueOf(Math.round(v))));
        right.add(new ColorPicker("Warna aksen custom", () -> custom.color, v -> custom.color = v));
        right.add(new Buttons(Buttons.primary("Test custom effect",
                () -> KillEffectsPage.test(g, KillEffectType.CUSTOM))));
        right.add(new Note("ID yang tidak dikenal atau butuh data tambahan akan diganti end_rod."));

        return List.of(new Column("particle.left", 1, true, left), new Column("particle.right", 1, true, right));
    }

    private static void toCustom(ModConfig c) {
        if (c.particles.preset == GraphicsPreset.CUSTOM) return;
        c.particles.density = c.effectiveDensity();
        c.particles.budgetPerTick = c.effectiveBudget();
        c.particles.maxDistance = c.effectiveDistance();
        c.particles.preset = GraphicsPreset.CUSTOM;
    }
}
