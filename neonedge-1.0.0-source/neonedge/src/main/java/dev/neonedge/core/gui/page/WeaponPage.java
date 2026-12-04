package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.PreviewCache;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.ColorPicker;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.ListEntry;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.PreviewBox;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.ItemCatalog;
import dev.neonedge.core.texture.ModelVariant;
import dev.neonedge.core.texture.TextureAnim;
import dev.neonedge.core.texture.TextureStyle;
import dev.neonedge.core.texture.UseAnimation;

import java.util.ArrayList;
import java.util.List;

public final class WeaponPage {
    private WeaponPage() {
    }

    /** Desain siap pakai: satu klik mengatur beberapa opsi sekaligus. */
    private record Design(String label, TextureStyle style, int color, TextureAnim animation, boolean glow) {
        void apply(ModConfig.ItemSettings s) {
            s.style = style;
            s.tintColor = color;
            s.tintStrength = 0f;
            s.animation = animation;
            s.glow = glow;
            s.enabled = true;
        }
    }

    private static final Design FUTURE = new Design("Futuristic", TextureStyle.FUTURISTIC, 0x2BF0FF, TextureAnim.SHIMMER, false);
    private static final Design GLOW = new Design("Glow", TextureStyle.NEON, 0x39F6FF, TextureAnim.PULSE, true);
    private static final Design RUNIC = new Design("Runic", TextureStyle.RUNIC, 0xB85CFF, TextureAnim.PULSE, false);
    private static final Design RESET = new Design("Vanilla", TextureStyle.VANILLA, 0xFF3DF2, TextureAnim.NONE, false);

    public static List<Column> build(ClientGui g) {
        ModConfig c = g.config();
        ClientGui.Selection sel = g.selection();
        List<Widget> list = new ArrayList<>();
        list.add(new Header("Senjata"));
        for (CatalogItem item : ItemCatalog.all()) {
            if (!item.isWeapon()) continue;
            list.add(new ListEntry(item.name(), item.id(), item.id().equals(sel.weapon),
                    () -> sel.weapon = item.id(),
                    () -> c.items.containsKey(item.id()) && c.items.get(item.id()).enabled,
                    () -> c.item(item.id()).enabled = !c.item(item.id()).enabled));
        }

        CatalogItem found = ItemCatalog.get(sel.weapon);
        CatalogItem item = found != null ? found : ItemCatalog.get("netherite_sword");
        ModConfig.ItemSettings s = c.item(item.id());
        List<Widget> out = new ArrayList<>();
        out.add(new Header(item.name()));
        out.add(new Toggle("Aktifkan kustomisasi", () -> s.enabled, v -> s.enabled = v));

        long time = g.host().millis();
        PreviewCache.Preview preview = g.previews().get(item.id(), item.targets().get(0), s);
        float progress = (time % 1100) / 700f;
        UseAnimation.Transform transform = s.useAnimation.at(progress, false);
        out.add(new PreviewBox(preview.beforeFrame(time), preview.afterFrame(time), transform,
                "Animasi: " + s.useAnimation.label));

        out.add(new Header("Desain siap pakai"));
        out.add(new Buttons(design(FUTURE, s), design(GLOW, s)));
        out.add(new Buttons(design(RUNIC, s), design(RESET, s)));
        if (item.id().equals("end_crystal")) {
            out.add(new Buttons(Buttons.primary("Pasang model Crystal 3D", () -> {
                s.model = ModelVariant.CRYSTAL_3D;
                s.enabled = true;
            })));
            out.add(new Note("Model 3D berlaku untuk item di tangan dan inventory. Crystal yang sudah diletakkan hanya berganti texture."));
        }
        out.add(new ColorPicker("Warna desain", () -> s.tintColor, v -> s.tintColor = v));

        out.add(new Header("Model & animasi"));
        TexturePage.addModelControls(g, out, item, s);
        TexturePage.addHandControls(out, s);
        out.add(new Dropdown<>(g, "Animasi saat digunakan", List.of(UseAnimation.values()), v -> v.label,
                s.useAnimation, v -> {
            s.useAnimation = v;
            if (v != UseAnimation.NONE) s.enabled = true;
        }));
        out.add(new Toggle("Glow", () -> s.glow, v -> {
            s.glow = v;
            if (v) s.enabled = true;
        }));
        out.add(new Note("Glow: terang penuh di first-person, plus garis tepi pada icon (perlu Terapkan)."));
        if (item.id().equals("trident")) {
            out.add(new Toggle("Jejak cahaya trident dilempar", () -> c.particles.tridentTrail,
                    v -> c.particles.tridentTrail = v));
        }
        out.add(new Note("Animasi dan ukuran hanya tampilan di layarmu; jangkauan dan kecepatan serang tidak berubah."));

        return List.of(new Column("weapon.list", 0.42f, true, list),
                new Column("weapon.detail." + item.id(), 0.58f, false, out));
    }

    private static Buttons.Button design(Design design, ModConfig.ItemSettings s) {
        return Buttons.of(design.label(), () -> design.apply(s));
    }
}
