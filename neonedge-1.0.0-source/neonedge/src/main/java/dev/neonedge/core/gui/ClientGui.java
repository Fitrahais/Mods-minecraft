package dev.neonedge.core.gui;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.gui.page.Column;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.TextField;
import dev.neonedge.core.gui.widget.Widget;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.Colors;
import dev.neonedge.core.texture.PackBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Layout, navigasi, dan input untuk seluruh menu. Tidak bergantung pada Minecraft. */
public final class ClientGui implements Dropdown.Opener, TextField.Focus {
    public static final int KEY_ESCAPE = 256;
    public static final int KEY_ENTER = 257;
    public static final int KEY_BACKSPACE = 259;
    private static final String SEARCH = "search";
    private static final int HEADER = 26;
    private static final int SIDEBAR = 112;
    private static final int FOOTER = 22;

    /** Pilihan yang sedang aktif di tiap halaman. */
    public static final class Selection {
        public CatalogItem.Category category;
        public String textureItem = "diamond_sword";
        public int textureTarget = 0;
        public int bulkStyle = 1;
        public String weapon = "netherite_sword";
        public KillEffectType effect = KillEffectType.LIGHTNING;
        public String newProfile = "";
        public String importName = "";
    }

    private record Placed(Widget widget, int x, int y, int width, int clipTop, int clipBottom) {
    }

    private record Area(String key, int x, int y, int width, int height, int content) {
    }

    private record Popup(List<String> options, int selected, Consumer<Integer> onSelect, int x, int y, int width,
                         int rows) {
    }

    private final GuiHost host;
    private final Ui ui = new Ui();
    private final Selection selection = new Selection();
    private final PreviewCache previews;
    private final List<Placed> placed = new ArrayList<>();
    private final List<Area> areas = new ArrayList<>();
    private final Map<String, Float> scroll = new HashMap<>();

    private PageId page = PageId.HOME;
    private long openedAt;
    private long pageChangedAt;
    private long lastFrame;
    private String query = "";

    private Popup popup;
    private int popupScroll;
    private Widget.Drag drag;

    private String focusId;
    private String focusValue = "";
    private Consumer<String> focusChange;
    private int focusMax;

    private String toast = "";
    private long toastUntil;
    private String confirmKey;
    private long confirmUntil;
    private String signature;
    private long signatureAt;

    // Posisi panel dari frame terakhir, dipakai untuk hit test.
    private int px, py, pw, ph;

    public ClientGui(GuiHost host) {
        this.host = host;
        this.previews = new PreviewCache(host);
    }

    /** Dipanggil setiap kali menu dibuka. */
    public void opened() {
        openedAt = host.millis();
        pageChangedAt = openedAt;
        lastFrame = openedAt;
        popup = null;
        drag = null;
        focusId = null;
        signature = null;
        previews.clear();
        String warning = host.configs().lastMessage();
        if (!warning.isEmpty()) toast(warning);
    }

    public void closed() {
        drag = null;
        popup = null;
        focusId = null;
        ConfigManager configs = host.configs();
        if (config().general.autoSave) configs.save();
    }

    public GuiHost host() { return host; }
    public ConfigManager configs() { return host.configs(); }
    public ModConfig config() { return host.configs().config(); }
    public Selection selection() { return selection; }
    public PreviewCache previews() { return previews; }
    public Ui ui() { return ui; }
    public PageId page() { return page; }
    public String query() { return query; }

    public void show(PageId next) {
        if (next == page) return;
        page = next;
        pageChangedAt = host.millis();
        popup = null;
        focusId = null;
    }

    public void setQuery(String value) {
        query = value;
        scroll.clear();
    }

    public void toast(String message) {
        toast = message;
        toastUntil = host.millis() + 4000;
    }

    /** True bila tombol berbahaya ditekan dua kali dalam 3 detik. */
    public boolean confirm(String key) {
        if (key.equals(confirmKey) && host.millis() < confirmUntil) {
            confirmKey = null;
            return true;
        }
        confirmKey = key;
        confirmUntil = host.millis() + 3000;
        return false;
    }

    public String confirmLabel(String key, String label) {
        return key.equals(confirmKey) && host.millis() < confirmUntil ? "Klik lagi: yakin?" : label;
    }

    /** True bila ada perubahan texture yang belum diterapkan. */
    public boolean pendingApply() {
        long now = host.millis();
        if (signature == null || now - signatureAt > 700) {
            signature = PackBuilder.signature(config(), configs().texturesDir(), configs().soundsDir());
            signatureAt = now;
        }
        String applied = configs().appliedSignature();
        if (applied.isEmpty()) {
            applied = PackBuilder.signature(ModConfig.createDefault(), configs().texturesDir(), configs().soundsDir());
        }
        return !signature.equals(applied);
    }

    public void apply() {
        configs().save();
        toast(host.applyPack());
        signature = null;
        previews.clear();
    }

    // ------------------------------------------------------------------ gambar

    public void draw(Canvas canvas, int width, int height, int mouseX, int mouseY) {
        long now = host.millis();
        ModConfig config = config();
        ui.delta = Math.min(0.1f, Math.max(0, now - lastFrame) / 1000f);
        lastFrame = now;
        ui.animate = config.general.animations;
        ui.accent = Hud.accent(config, now);
        ui.mouseX = mouseX;
        ui.mouseY = mouseY;

        float open = config.general.animations ? ease((now - openedAt) / 220f) : 1f;
        pw = Math.min(width - 8, 560);
        ph = Math.min(height - 8, 340);
        px = (width - pw) / 2;
        py = (height - ph) / 2 + Math.round((1 - open) * 14);

        canvas.fill(0, 0, width, height, Colors.alpha(Theme.BACKDROP, (Theme.BACKDROP >>> 24) / 255f * open));
        Canvas faded = new FadeCanvas(canvas, open);
        ui.canvas = faded;
        ui.hoverAllowed = popup == null;

        ui.round(px, py, pw, ph, Theme.PANEL);
        ui.rect(px + 1, py, pw - 2, 1, ui.accentArgb());
        drawHeader();
        drawSidebar();

        boolean pending = pendingApply();
        boolean footer = pending || now < toastUntil;
        float transition = config.general.animations ? ease((now - pageChangedAt) / 180f) : 1f;
        ui.canvas = new FadeCanvas(faded, 0.15f + 0.85f * transition);
        drawContent(Math.round((1 - transition) * 18), footer);
        ui.canvas = faded;
        if (footer) drawFooter(pending, now);
        ui.hoverAllowed = true;
        if (popup != null) drawPopup(height);
        ui.canvas = canvas;
    }

    private void drawHeader() {
        ui.text("NEON", px + 10, py + 9, ui.accentArgb());
        ui.text("EDGE", px + 10 + ui.width("NEON"), py + 9, Theme.TEXT);
        int sx = px + SIDEBAR + 6;
        int sw = pw - SIDEBAR - 32;
        boolean focused = SEARCH.equals(focusId);
        ui.round(sx, py + 5, sw, 16, Theme.SURFACE);
        if (focused) ui.outline(sx, py + 5, sw, 16, ui.accentArgb());
        if (query.isEmpty() && !focused) {
            ui.text("Cari item atau pengaturan...", sx + 6, py + 9, Theme.MUTED);
        } else {
            ui.text(ui.fit(query, sw - 24), sx + 6, py + 9, Theme.TEXT);
            if (focused && (host.millis() / 500) % 2 == 0) {
                ui.rect(sx + 7 + Math.min(sw - 24, ui.width(query)), py + 8, 1, 10, ui.accentArgb());
            }
        }
        if (!query.isEmpty()) ui.text("x", sx + sw - 10, py + 9, Theme.MUTED);
        boolean hover = ui.hover(px + pw - 22, py + 5, 17, 16);
        ui.round(px + pw - 22, py + 5, 17, 16, hover ? 0xFF4A1F2C : Theme.SURFACE);
        ui.text("X", px + pw - 16, py + 9, hover ? Theme.DANGER : Theme.MUTED);
        ui.rect(px, py + HEADER, pw, 1, Theme.BORDER);
    }

    private int menuStep() {
        return Math.min(22, (ph - HEADER - 6) / PageId.values().length);
    }

    private void drawSidebar() {
        ui.rect(px, py + HEADER + 1, SIDEBAR, ph - HEADER - 2, Theme.SIDEBAR);
        int step = menuStep();
        int y = py + HEADER + 4;
        float target = y + page.ordinal() * step;
        int indicator = Math.round(ui.anim("menu", target - y)) + y;
        ui.round(px + 4, indicator, SIDEBAR - 8, step - 2, 0xFF000000 | Colors.mix(Theme.SIDEBAR, ui.accent, 0.22f));
        ui.rect(px + 4, indicator + 2, 2, step - 6, ui.accentArgb());
        for (PageId id : PageId.values()) {
            boolean hover = ui.hover(px + 4, y, SIDEBAR - 8, step - 2);
            ui.text(ui.fit(id.title, SIDEBAR - 14), px + 10, y + (step - 10) / 2,
                    id == page || hover ? Theme.TEXT : Theme.MUTED);
            y += step;
        }
    }

    private void drawContent(int offset, boolean footer) {
        placed.clear();
        areas.clear();
        int left = px + SIDEBAR + 6;
        int top = py + HEADER + 5;
        int width = pw - SIDEBAR - 11;
        int height = ph - HEADER - 9 - (footer ? FOOTER : 0);
        List<Column> columns = page.build(this);
        float total = 0;
        for (Column c : columns) total += c.weight();
        int gap = 7;
        int usable = width - gap * (columns.size() - 1);
        int x = left;
        for (Column column : columns) {
            int cw = Math.round(usable * column.weight() / total);
            List<Widget> widgets = column.filterable() ? filter(column.widgets()) : column.widgets();
            int inner = cw - 5;
            int content = 0;
            for (Widget w : widgets) content += w.height(ui, inner);
            float max = Math.max(0, content - height);
            float offsetY = Math.max(0, Math.min(max, scroll.getOrDefault(column.key(), 0f)));
            scroll.put(column.key(), offsetY);
            areas.add(new Area(column.key(), x, top, cw, height, content));

            boolean inside = ui.mouseX >= x && ui.mouseX < x + cw && ui.mouseY >= top && ui.mouseY < top + height;
            ui.hoverAllowed = popup == null && inside;
            ui.canvas.pushClip(x + Math.min(offset, 0), top, x + cw + offset, top + height);
            int y = top - Math.round(offsetY);
            for (Widget w : widgets) {
                int h = w.height(ui, inner);
                if (y + h > top && y < top + height) {
                    w.draw(ui, x + offset, y, inner);
                    placed.add(new Placed(w, x + offset, y, inner, top, top + height));
                }
                y += h;
            }
            if (widgets.isEmpty()) ui.text("Tidak ada hasil", x + 4, top + 5, Theme.MUTED);
            ui.canvas.popClip();
            if (max > 0) {
                int bar = Math.max(12, Math.round(height * height / (float) content));
                int barY = top + Math.round((height - bar) * offsetY / max);
                ui.rect(x + cw - 2, top, 2, height, Theme.SURFACE);
                ui.rect(x + cw - 2, barY, 2, bar, ui.accentArgb());
            }
            x += cw + gap;
        }
        ui.hoverAllowed = popup == null;
    }

    private List<Widget> filter(List<Widget> widgets) {
        if (query.isBlank() || page == PageId.HOME) return widgets;
        String needle = query.toLowerCase(Locale.ROOT).trim();
        List<Widget> out = new ArrayList<>();
        Widget header = null;
        for (Widget w : widgets) {
            if (w.isHeader()) {
                header = w;
                continue;
            }
            String text = w.searchText();
            if (text != null && text.toLowerCase(Locale.ROOT).contains(needle)) {
                if (header != null) {
                    out.add(header);
                    header = null;
                }
                out.add(w);
            }
        }
        return out;
    }

    private void drawFooter(boolean pending, long now) {
        int x = px + SIDEBAR + 6;
        int y = py + ph - FOOTER - 1;
        int w = pw - SIDEBAR - 11;
        ui.round(x, y, w, FOOTER - 3, Theme.SURFACE);
        boolean showToast = now < toastUntil;
        String message = showToast ? toast : "Perubahan texture belum diterapkan";
        int room = w - (pending ? 90 : 12);
        ui.text(ui.fit(message, room), x + 6, y + 6, showToast ? Theme.TEXT : Theme.WARNING);
        if (pending) {
            boolean hover = ui.hover(x + w - 78, y + 2, 76, FOOTER - 7);
            ui.round(x + w - 78, y + 2, 76, FOOTER - 7,
                    0xFF000000 | Colors.mix(Theme.SURFACE_HOVER, ui.accent, hover ? 0.75f : 0.5f));
            String label = "Terapkan";
            ui.text(label, x + w - 40 - ui.width(label) / 2, y + 6, Theme.TEXT);
        }
    }

    private void drawPopup(int screenHeight) {
        Popup p = popup;
        int h = p.rows * 13 + 4;
        ui.round(p.x - 1, p.y - 1, p.width + 2, h + 2, ui.accentArgb());
        ui.round(p.x, p.y, p.width, h, 0xFF121420);
        for (int row = 0; row < p.rows; row++) {
            int i = row + popupScroll;
            if (i >= p.options.size()) break;
            int y = p.y + 2 + row * 13;
            if (ui.hover(p.x, y, p.width, 13)) ui.rect(p.x + 1, y, p.width - 2, 13, Theme.SURFACE_HOVER);
            ui.text(ui.fit(p.options.get(i), p.width - 14), p.x + 6, y + 3,
                    i == p.selected ? ui.accentArgb() : Theme.TEXT);
        }
        if (p.options.size() > p.rows) {
            int track = h - 4;
            int bar = Math.max(8, track * p.rows / p.options.size());
            int offset = (track - bar) * popupScroll / (p.options.size() - p.rows);
            ui.rect(p.x + p.width - 3, p.y + 2 + offset, 2, bar, ui.accentArgb());
        }
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // ------------------------------------------------------------------ input

    @Override
    public void open(List<String> options, int selected, Consumer<Integer> onSelect, int x, int y, int width) {
        int bottom = py + ph - 3;
        int rows = Math.min(options.size(), 9);
        // Buka ke atas bila ruang di bawah tidak cukup.
        if (y + rows * 13 + 4 > bottom) {
            int above = y - 18 - (rows * 13 + 4);
            if (above >= py + 2) y = above;
            else y = Math.max(py + 2, bottom - (rows * 13 + 4));
        }
        popup = new Popup(List.copyOf(options), selected, onSelect, x, y, width, rows);
        popupScroll = Math.max(0, Math.min(options.size() - rows, selected - rows / 2));
    }

    @Override
    public boolean isFocused(String id) {
        return id.equals(focusId);
    }

    @Override
    public void focus(String id, String value, Consumer<String> onChange, int maxLength) {
        focusId = id;
        focusValue = value;
        focusChange = onChange;
        focusMax = maxLength;
    }

    public void mouseDown(double mx, double my, int button) {
        if (button != 0) return;
        if (popup != null) {
            Popup p = popup;
            popup = null;
            if (mx >= p.x && mx < p.x + p.width && my >= p.y + 2 && my < p.y + 2 + p.rows * 13) {
                int i = (int) ((my - p.y - 2) / 13) + popupScroll;
                if (i >= 0 && i < p.options.size()) {
                    p.onSelect.accept(i);
                    changed();
                }
            }
            return;
        }
        focusId = null;
        // Header
        if (my >= py + 5 && my < py + 21) {
            int sx = px + SIDEBAR + 6;
            int sw = pw - SIDEBAR - 32;
            if (mx >= px + pw - 22 && mx < px + pw - 5) {
                host.close();
                return;
            }
            if (mx >= sx && mx < sx + sw) {
                if (!query.isEmpty() && mx >= sx + sw - 16) setQuery("");
                else focus(SEARCH, query, this::setQuery, 40);
                return;
            }
        }
        // Sidebar
        if (mx >= px + 4 && mx < px + SIDEBAR - 4 && my >= py + HEADER + 4) {
            int i = (int) ((my - py - HEADER - 4) / menuStep());
            if (i >= 0 && i < PageId.values().length) {
                setQuery("");
                show(PageId.values()[i]);
            }
            return;
        }
        // Footer
        int fy = py + ph - FOOTER - 1;
        int fx = px + SIDEBAR + 6;
        int fw = pw - SIDEBAR - 11;
        if (my >= fy && my < fy + FOOTER && mx >= fx + fw - 78 && mx < fx + fw && pendingApply()) {
            apply();
            return;
        }
        for (Placed p : placed) {
            int h = p.widget.height(ui, p.width);
            if (mx >= p.x && mx < p.x + p.width && my >= Math.max(p.y, p.clipTop)
                    && my < Math.min(p.y + h, p.clipBottom)) {
                Widget.Drag started = p.widget.click(mx, my, p.x, p.y, p.width);
                if (started != null) {
                    drag = started;
                    changed();
                }
                return;
            }
        }
    }

    public void mouseDrag(double mx, double my) {
        if (drag != null) {
            drag.move(mx, my);
            changed();
        }
    }

    public void mouseUp() {
        drag = null;
    }

    public void scroll(double mx, double my, double amount) {
        if (popup != null) {
            int max = popup.options.size() - popup.rows;
            popupScroll = Math.max(0, Math.min(max, popupScroll - (int) Math.signum(amount)));
            return;
        }
        for (Area a : areas) {
            if (mx >= a.x && mx < a.x + a.width && my >= a.y && my < a.y + a.height) {
                float max = Math.max(0, a.content - a.height);
                float next = scroll.getOrDefault(a.key, 0f) - (float) amount * 18f;
                scroll.put(a.key, Math.max(0, Math.min(max, next)));
            }
        }
    }

    /** True bila tombol dipakai oleh GUI. */
    public boolean keyDown(int key) {
        if (key == KEY_ESCAPE) {
            if (popup != null) popup = null;
            else if (focusId != null) focusId = null;
            else host.close();
            return true;
        }
        if (focusId != null) {
            if (key == KEY_BACKSPACE && !focusValue.isEmpty()) {
                int cut = focusValue.offsetByCodePoints(focusValue.length(), -1);
                setFocusValue(focusValue.substring(0, cut));
            } else if (key == KEY_ENTER) {
                focusId = null;
            }
            return true;
        }
        return false;
    }

    /** True bila sedang mengetik, agar tombol pembuka menu tidak menutupnya. */
    public boolean isTyping() {
        return focusId != null;
    }

    public void charTyped(int codepoint) {
        if (focusId == null || codepoint < 32 || codepoint == 127) return;
        if (focusValue.length() < focusMax) setFocusValue(focusValue + new String(Character.toChars(codepoint)));
    }

    private void setFocusValue(String value) {
        focusValue = value;
        focusChange.accept(value);
        changed();
    }

    private void changed() {
        signature = null;
    }

    /** Menangani file yang diseret ke jendela game: PNG, OGG, atau JSON config. */
    public void filesDropped(List<Path> files) {
        for (Path file : files) {
            String name = file.getFileName().toString();
            String lower = name.toLowerCase(Locale.ROOT);
            String safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
            try {
                if (lower.endsWith(".png")) {
                    Files.createDirectories(configs().texturesDir());
                    Files.copy(file, configs().texturesDir().resolve(safe), StandardCopyOption.REPLACE_EXISTING);
                    if (page == PageId.TEXTURES) {
                        dev.neonedge.core.gui.page.TexturePage.assignImport(this, safe);
                        toast("Diimport dan dipasang: " + safe);
                    } else {
                        toast("Diimport: " + safe + " (pilih di Texture Manager)");
                    }
                } else if (lower.endsWith(".ogg")) {
                    Files.createDirectories(configs().soundsDir());
                    Files.copy(file, configs().soundsDir().resolve(safe), StandardCopyOption.REPLACE_EXISTING);
                    dev.neonedge.core.gui.page.SoundPage.useCustom(this, safe);
                    toast("Suara custom dipasang, klik Terapkan");
                } else if (lower.endsWith(".json")) {
                    String profile = configs().importFile(file);
                    toast(profile != null ? "Profil diimport: " + profile : configs().lastMessage());
                } else {
                    toast("Format tidak didukung: " + name);
                }
            } catch (IOException e) {
                toast("Gagal import " + name + ": " + e.getMessage());
            }
        }
        previews.clear();
        changed();
    }

    /** Nama file di folder dengan ekstensi tertentu, terurut. */
    public static List<String> listFiles(Path dir, String extension) {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(extension))
                    .sorted(String::compareToIgnoreCase)
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }
}
