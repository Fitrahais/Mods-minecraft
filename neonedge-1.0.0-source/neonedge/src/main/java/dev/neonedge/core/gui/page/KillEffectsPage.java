package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.PageId;
import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.ColorPicker;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.ListEntry;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.Slider;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class KillEffectsPage {
    private KillEffectsPage() {
    }

    static void test(ClientGui g, KillEffectType type) {
        if (!g.host().testEffect(type)) g.toast("Masuk ke dunia/server dulu untuk test efek");
    }

    public static List<Column> build(ClientGui g) {
        ModConfig c = g.config();
        ClientGui.Selection sel = g.selection();
        List<Widget> list = new ArrayList<>();
        list.add(new Toggle("Semua kill effects", () -> c.general.killEffectsEnabled,
                v -> c.general.killEffectsEnabled = v));
        list.add(new Header("Efek"));
        for (KillEffectType type : KillEffectType.values()) {
            ModConfig.EffectSettings e = c.effect(type);
            list.add(new ListEntry(type.label, "effect efek " + type.name(), type == sel.effect,
                    () -> sel.effect = type, () -> e.enabled, () -> e.enabled = !e.enabled));
        }
        list.add(new Header("Combo & counter"));
        list.add(new Toggle("Combo kill effect", () -> c.kill.comboEnabled, v -> c.kill.comboEnabled = v));
        list.add(new Slider("Jendela combo", 2f, 30f, 1f, () -> c.kill.comboWindowSeconds,
                v -> c.kill.comboWindowSeconds = v, v -> Math.round(v) + " dtk"));
        list.add(new Toggle("Hitung mob juga", () -> c.kill.countMobs, v -> c.kill.countMobs = v));
        list.add(new Toggle("Tampilkan kill counter", () -> c.hud.showCounter, v -> c.hud.showCounter = v));
        list.add(new Toggle("Tampilkan teks combo", () -> c.hud.showCombo, v -> c.hud.showCombo = v));

        KillEffectType type = sel.effect;
        ModConfig.EffectSettings e = c.effect(type);
        List<Widget> out = new ArrayList<>();
        out.add(new Header(type.label));
        out.add(new Toggle("Aktif", () -> e.enabled, v -> e.enabled = v));
        out.add(new ColorPicker("Warna efek", () -> e.color, v -> e.color = v));
        out.add(new Slider("Intensitas", 0.25f, 2f, 0.05f, () -> e.intensity, v -> e.intensity = v, Slider.percent()));
        out.add(new Slider("Durasi", 0.25f, 4f, 0.25f, () -> e.duration, v -> e.duration = v,
                v -> String.format(Locale.ROOT, "%.2f dtk", v)));
        if (type == KillEffectType.BLOOD) {
            out.add(new Note("Opsional dan mati secara default.", Theme.WARNING));
        }
        if (type == KillEffectType.CUSTOM) {
            out.add(new Buttons(Buttons.of("Atur partikel custom", () -> g.show(PageId.PARTICLES))));
        }
        out.add(new Buttons(Buttons.primary("Test efek ini", () -> test(g, type)),
                Buttons.of("Test gabungan", () -> test(g, null))));
        out.add(new Buttons(Buttons.of("Reset efek ini", () -> c.kill.effects.put(type, type.defaults()))));
        out.add(new Note("Beberapa efek bisa aktif bersamaan. Efek muncul di posisi korban saat kill terdeteksi: "
                + "kamu baru saja mengenainya (melee, proyektil, crystal) atau korban mati dekat anchor yang kamu pakai."));
        return List.of(new Column("kill.list", 0.46f, true, list),
                new Column("kill.detail." + type, 0.54f, false, out));
    }
}
