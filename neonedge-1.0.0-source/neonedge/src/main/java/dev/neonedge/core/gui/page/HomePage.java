package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.GraphicsPreset;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.ComboTracker;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.PageId;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.ListEntry;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.ItemCatalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HomePage {
    private HomePage() {
    }

    public static List<Column> build(ClientGui g) {
        if (!g.query().isBlank()) return List.of(new Column("home.search", 1, false, search(g)));
        ModConfig c = g.config();
        ComboTracker combo = g.host().engine().combo();

        List<Widget> left = new ArrayList<>();
        left.add(new Header("Statistik"));
        left.add(new Note("Kill sesi ini: " + combo.sessionKills()
                + "\nKill total: " + combo.totalKills()
                + "\nKillstreak: " + combo.streak()
                + "\nCombo terbaik: x" + combo.bestCombo(), 0xFFE8EAF6));
        left.add(new Header("Aksi cepat"));
        left.add(new Buttons(Buttons.primary("Terapkan texture", g::apply)));
        left.add(new Buttons(Buttons.of("Test kill effect", () -> KillEffectsPage.test(g, null))));
        left.add(new Buttons(Buttons.of("Simpan config",
                () -> g.toast(g.configs().save() ? "Config tersimpan" : g.configs().lastMessage()))));
        left.add(new Note("Menu dibuka dengan Right Shift (bisa diubah di Options > Controls)."));

        List<Widget> right = new ArrayList<>();
        right.add(new Header("Fitur"));
        right.add(new Toggle("Texture custom", () -> c.general.texturesEnabled, v -> c.general.texturesEnabled = v));
        right.add(new Toggle("Kill effects", () -> c.general.killEffectsEnabled, v -> c.general.killEffectsEnabled = v));
        right.add(new Toggle("HUD kill counter", () -> c.hud.enabled, v -> c.hud.enabled = v));
        right.add(new Dropdown<>(g, "Preset grafis", List.of(GraphicsPreset.values()), p -> p.label,
                c.particles.preset, p -> c.particles.preset = p));
        long enabled = c.items.entrySet().stream()
                .filter(e -> e.getValue().enabled && ItemCatalog.get(e.getKey()) != null).count();
        right.add(new Header("Ringkasan"));
        right.add(new Note("Profil aktif: " + g.configs().activeProfile()
                + "\nItem dengan custom aktif: " + enabled
                + "\nEfek kill aktif: " + c.kill.effects.values().stream().filter(e -> e.enabled).count()));

        return List.of(new Column("home.left", 1, false, left), new Column("home.right", 1, false, right));
    }

    /** Hasil pencarian global: halaman, item, dan nama pengaturan. */
    private static List<Widget> search(ClientGui g) {
        String needle = g.query().toLowerCase(Locale.ROOT).trim();
        List<Widget> out = new ArrayList<>();
        out.add(new Header("Hasil pencarian"));
        for (CatalogItem item : ItemCatalog.all()) {
            if ((item.name() + " " + item.id()).toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(new ListEntry("Item: " + item.name(), item.id(), false, () -> {
                    g.selection().category = null;
                    g.selection().textureItem = item.id();
                    g.selection().textureTarget = 0;
                    g.setQuery("");
                    g.show(PageId.TEXTURES);
                }, null, null));
            }
        }
        for (PageId page : PageId.values()) {
            if (page == PageId.HOME) continue;
            if (page.title.toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(link(g, page, "Menu: " + page.title));
            }
            if (page == PageId.TEXTURES) continue;
            List<String> seen = new ArrayList<>();
            for (Column column : page.build(g)) {
                for (Widget w : column.widgets()) {
                    String text = w.searchText();
                    if (text != null && !(w instanceof ListEntry) && !seen.contains(text)
                            && text.toLowerCase(Locale.ROOT).contains(needle)) {
                        seen.add(text);
                        out.add(link(g, page, page.title + " > " + text));
                    }
                }
            }
        }
        if (out.size() == 1) out.add(new Note("Tidak ada yang cocok."));
        return out;
    }

    private static Widget link(ClientGui g, PageId page, String label) {
        return new ListEntry(label, "", false, () -> {
            g.setQuery("");
            g.show(page);
        }, null, null);
    }
}
