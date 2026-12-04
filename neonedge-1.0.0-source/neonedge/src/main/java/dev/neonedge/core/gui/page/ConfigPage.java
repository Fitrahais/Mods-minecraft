package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.config.ModConfig;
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

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ConfigPage {
    private ConfigPage() {
    }

    public static List<Column> build(ClientGui g) {
        ModConfig c = g.config();
        ConfigManager m = g.configs();
        ClientGui.Selection sel = g.selection();

        List<Widget> left = new ArrayList<>();
        left.add(new Header("Profil"));
        left.add(new Dropdown<>(g, "Profil aktif", m.profiles(), v -> v, m.activeProfile(), v -> {
            if (m.switchProfile(v)) g.toast("Profil: " + v + " (cek tombol Terapkan)");
            else g.toast("Profil tidak ditemukan");
        }));
        left.add(new TextField(g, "Nama profil baru", sel.newProfile, v -> sel.newProfile = v, 32));
        left.add(new Buttons(
                Buttons.of("Buat profil", () -> {
                    String name = sel.newProfile.isBlank() ? "profil" : sel.newProfile;
                    g.toast("Profil dibuat: " + m.createProfile(name));
                    sel.newProfile = "";
                }),
                Buttons.of(g.confirmLabel("profile.delete", "Hapus profil"), () -> {
                    if (!g.confirm("profile.delete")) return;
                    String name = m.activeProfile();
                    g.toast(m.deleteProfile(name) ? "Dihapus: " + name : "Profil terakhir tidak bisa dihapus");
                })));
        left.add(new Header("Konfigurasi"));
        left.add(new Buttons(
                Buttons.primary("Save", () -> g.toast(m.save() ? "Tersimpan" : m.lastMessage())),
                Buttons.of("Load", () -> g.toast(m.load() ? "Dimuat dari disk" : "Gagal memuat"))));
        left.add(new Buttons(Buttons.of(g.confirmLabel("config.reset", "Reset settings"), () -> {
            if (!g.confirm("config.reset")) return;
            m.reset();
            g.toast("Pengaturan kembali ke default");
        })));
        left.add(new Toggle("Auto-save saat menu ditutup", () -> c.general.autoSave, v -> c.general.autoSave = v));

        left.add(new Header("Export & import"));
        left.add(new Buttons(
                Buttons.of("Export config", () -> {
                    Path file = m.exportConfig();
                    g.toast(file != null ? "Export: exports/" + file.getFileName() : m.lastMessage());
                }),
                Buttons.of("Buka folder", () -> g.host().openFolder(m.root()))));
        List<String> imports = m.importableConfigs();
        String chosen = imports.contains(sel.importName) ? sel.importName : null;
        left.add(new Dropdown<>(g, "File di folder imports", imports, v -> v, chosen, v -> sel.importName = v));
        left.add(new Buttons(Buttons.of("Import config", () -> {
            if (chosen == null) {
                g.toast("Taruh .json di config/neonedge/imports lalu pilih");
                return;
            }
            String name = m.importConfig(chosen);
            g.toast(name != null ? "Diimport sebagai: " + name : m.lastMessage());
        })));

        List<Widget> right = new ArrayList<>();
        right.add(new Header("Tampilan menu"));
        right.add(new Toggle("Accent RGB bergerak", () -> c.general.rgbAccent, v -> c.general.rgbAccent = v));
        right.add(new Slider("Kecepatan RGB", 0.05f, 2f, 0.05f, () -> c.general.rgbSpeed,
                v -> c.general.rgbSpeed = v, Slider.times()));
        right.add(new ColorPicker("Warna accent tetap", () -> c.general.accentColor, v -> {
            c.general.accentColor = v;
            c.general.rgbAccent = false;
        }));
        right.add(new Toggle("Animasi transisi", () -> c.general.animations, v -> c.general.animations = v));
        right.add(new Header("Statistik"));
        right.add(new Buttons(Buttons.of(g.confirmLabel("stats.reset", "Reset kill counter"), () -> {
            if (!g.confirm("stats.reset")) return;
            g.host().engine().combo().resetStats();
            m.setStats(0, 0);
            m.saveState();
        })));
        right.add(new Note("File disimpan di folder config/neonedge pada direktori game."));

        return List.of(new Column("config.left", 1, true, left), new Column("config.right", 1, true, right));
    }
}
