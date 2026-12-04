package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.PreviewCache;
import dev.neonedge.core.gui.Theme;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.ColorPicker;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.ListEntry;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.PreviewBox;
import dev.neonedge.core.gui.widget.Slider;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.ItemCatalog;
import dev.neonedge.core.texture.ModelVariant;
import dev.neonedge.core.texture.PngIO;
import dev.neonedge.core.texture.TextureAnim;
import dev.neonedge.core.texture.TextureProcessor;
import dev.neonedge.core.texture.TextureStyle;
import dev.neonedge.core.texture.TextureTarget;
import dev.neonedge.core.texture.UseAnimation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class TexturePage {
    private static final String NO_IMPORT = "(tidak dipakai)";

    private TexturePage() {
    }

    public static List<Column> build(ClientGui g) {
        return List.of(new Column("tex.list", 0.42f, true, list(g)),
                new Column("tex.detail." + g.selection().textureItem, 0.58f, false, detail(g)));
    }

    private static List<Widget> list(ClientGui g) {
        ModConfig c = g.config();
        ClientGui.Selection sel = g.selection();
        List<Widget> out = new ArrayList<>();
        List<String> categories = new ArrayList<>();
        categories.add("Semua");
        for (CatalogItem.Category category : CatalogItem.Category.values()) categories.add(category.label);
        String current = sel.category == null ? "Semua" : sel.category.label;
        out.add(new Dropdown<>(g, "Kategori", categories, s -> s, current, s -> {
            int i = categories.indexOf(s);
            sel.category = i <= 0 ? null : CatalogItem.Category.values()[i - 1];
        }));
        List<CatalogItem> items = sel.category == null ? ItemCatalog.all() : ItemCatalog.inCategory(sel.category);

        List<TextureStyle> packs = List.of(TextureStyle.values());
        out.add(new Dropdown<>(g, "Pack bawaan (massal)", packs, s -> s.label,
                packs.get(sel.bulkStyle), s -> sel.bulkStyle = s.ordinal()));
        out.add(new Buttons(
                Buttons.of("Pasang", () -> {
                    TextureStyle style = TextureStyle.values()[sel.bulkStyle];
                    for (CatalogItem item : items) {
                        ModConfig.ItemSettings s = c.item(item.id());
                        s.style = style;
                        s.enabled = true;
                    }
                    g.toast(style.label + " dipasang ke " + items.size() + " item, klik Terapkan");
                }),
                Buttons.of("Matikan", () -> {
                    for (CatalogItem item : items) {
                        ModConfig.ItemSettings s = c.items.get(item.id());
                        if (s != null) s.enabled = false;
                    }
                })));
        out.add(new Header("Item"));
        for (CatalogItem item : items) {
            out.add(new ListEntry(item.name(), item.id() + " " + item.category().label,
                    item.id().equals(sel.textureItem),
                    () -> {
                        sel.textureItem = item.id();
                        sel.textureTarget = 0;
                    },
                    () -> c.items.containsKey(item.id()) && c.items.get(item.id()).enabled,
                    () -> c.item(item.id()).enabled = !c.item(item.id()).enabled));
        }
        return out;
    }

    private static CatalogItem selected(ClientGui g) {
        CatalogItem item = ItemCatalog.get(g.selection().textureItem);
        return item != null ? item : ItemCatalog.all().get(0);
    }

    private static List<Widget> detail(ClientGui g) {
        ModConfig c = g.config();
        CatalogItem item = selected(g);
        ModConfig.ItemSettings s = c.item(item.id());
        ClientGui.Selection sel = g.selection();
        int index = Math.max(0, Math.min(item.targets().size() - 1, sel.textureTarget));
        TextureTarget target = item.targets().get(index);

        List<Widget> out = new ArrayList<>();
        out.add(new Header(item.name()));
        if (!c.general.texturesEnabled) {
            out.add(new Note("Texture custom sedang dimatikan di Home.", Theme.WARNING));
        }
        out.add(new Toggle("Aktifkan custom item ini", () -> s.enabled, v -> s.enabled = v));
        if (item.targets().size() > 1) {
            out.add(new Dropdown<>(g, "Bagian texture", item.targets(), TextureTarget::label, target,
                    t -> sel.textureTarget = item.targets().indexOf(t)));
        }

        PreviewCache.Preview preview = g.previews().get(item.id(), target, s);
        long time = g.host().millis();
        String caption = preview.note().isEmpty()
                ? (preview.after() == null ? "" : preview.after().width + " x " + preview.after().height / preview.frames()
                + (preview.frames() > 1 ? ", " + preview.frames() + " frame" : ""))
                : preview.note();
        out.add(new PreviewBox(preview.beforeFrame(time), preview.afterFrame(time),
                UseAnimation.Transform.IDENTITY, caption));

        boolean hasImport = s.imports.containsKey(target.key());
        out.add(new Dropdown<>(g, "Pack bawaan", List.of(TextureStyle.values()), v -> v.label, s.style, v -> {
            s.style = v;
            s.enabled = true;
        }));
        if (hasImport) out.add(new Note("PNG import menggantikan pack bawaan untuk bagian ini."));

        List<String> files = new ArrayList<>();
        files.add(NO_IMPORT);
        files.addAll(ClientGui.listFiles(g.configs().texturesDir(), ".png"));
        out.add(new Dropdown<>(g, "Import PNG", files, v -> v, s.imports.getOrDefault(target.key(), NO_IMPORT), v -> {
            if (v.equals(NO_IMPORT)) {
                s.imports.remove(target.key());
            } else {
                s.imports.put(target.key(), v);
                s.enabled = true;
            }
        }));
        out.add(new Buttons(
                Buttons.of("Buka folder", () -> g.host().openFolder(g.configs().texturesDir())),
                Buttons.of("Buat template", () -> template(g, target))));
        out.add(new Note("Atau seret file PNG ke jendela game saat menu ini terbuka."));

        out.add(new Header("Warna & animasi"));
        out.add(new ColorPicker("Warna tint / accent", () -> s.tintColor, v -> s.tintColor = v));
        out.add(new Slider("Kekuatan tint", 0f, 1f, 0.05f, () -> s.tintStrength, v -> {
            s.tintStrength = v;
            if (v > 0) s.enabled = true;
        }, Slider.percent()));
        if (target.animatable()) {
            out.add(new Dropdown<>(g, "Animasi texture", List.of(TextureAnim.values()), v -> v.label, s.animation, v -> {
                s.animation = v;
                if (v != TextureAnim.NONE) s.enabled = true;
            }));
            if (s.animation != TextureAnim.NONE) {
                out.add(new Slider("Kecepatan animasi", 0.25f, 4f, 0.25f, () -> s.animationSpeed,
                        v -> s.animationSpeed = v, Slider.times()));
            }
        } else {
            out.add(new Note("Texture entity tidak mendukung animasi (batasan Minecraft)."));
        }

        out.add(new Header("Model & ukuran"));
        addModelControls(g, out, item, s);
        addHandControls(out, s);
        out.add(new Buttons(new Buttons.Button(g.confirmLabel("item.reset", "Reset item ini"), () -> {
            if (g.confirm("item.reset")) c.items.put(item.id(), new ModConfig.ItemSettings());
        }, false)));
        return out;
    }

    static void addModelControls(ClientGui g, List<Widget> out, CatalogItem item, ModConfig.ItemSettings s) {
        List<ModelVariant> variants = item.modelVariants();
        if (variants.size() <= 1) {
            out.add(new Note("Item ini memakai model vanilla."));
            return;
        }
        ModelVariant current = variants.contains(s.model) ? s.model : ModelVariant.DEFAULT;
        out.add(new Dropdown<>(g, "Model (perlu Terapkan)", variants, v -> v.label, current, v -> {
            s.model = v;
            if (v != ModelVariant.DEFAULT) s.enabled = true;
        }));
        if (current == ModelVariant.CUSTOM_LENGTH) {
            out.add(new Slider("Panjang sword", 0.5f, 1.8f, 0.05f, () -> s.modelLength,
                    v -> s.modelLength = v, Slider.times()));
        }
    }

    static void addHandControls(List<Widget> out, ModConfig.ItemSettings s) {
        out.add(new Slider("Ukuran di tangan", 0.4f, 1.6f, 0.05f, () -> s.handScale, v -> {
            s.handScale = v;
            s.enabled = true;
        }, Slider.times()));
        out.add(new Slider("Tinggi di tangan", -0.5f, 0.3f, 0.05f, () -> s.handHeight, v -> {
            s.handHeight = v;
            s.enabled = true;
        }, v -> String.format(java.util.Locale.ROOT, "%+.2f", v)));
    }

    /** Menyalin texture vanilla ke folder import sebagai bahan edit. */
    private static void template(ClientGui g, TextureTarget target) {
        TextureProcessor processor = new TextureProcessor(g.host().vanilla(), g.configs().texturesDir());
        try {
            String path = processor.resolvePath(target);
            if (path == null) {
                g.toast("Texture tidak ada di versi ini");
                return;
            }
            Path file = g.configs().texturesDir().resolve(target.key() + "_template.png");
            if (Files.exists(file)) {
                g.toast("Sudah ada: " + file.getFileName());
                return;
            }
            Files.createDirectories(file.getParent());
            Files.write(file, PngIO.write(processor.loadVanilla(path)));
            g.toast("Template dibuat: " + file.getFileName());
        } catch (IOException e) {
            g.toast("Gagal membuat template: " + e.getMessage());
        }
    }

    /** Dipakai drag-and-drop: pasang file ke bagian texture yang sedang dipilih. */
    public static void assignImport(ClientGui g, String fileName) {
        CatalogItem item = selected(g);
        int index = Math.max(0, Math.min(item.targets().size() - 1, g.selection().textureTarget));
        ModConfig.ItemSettings s = g.config().item(item.id());
        s.imports.put(item.targets().get(index).key(), fileName);
        s.enabled = true;
    }
}
