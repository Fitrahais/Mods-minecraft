package dev.neonedge.core.gui.page;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.KillSound;
import dev.neonedge.core.effect.SoundRequest;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.widget.Buttons;
import dev.neonedge.core.gui.widget.Dropdown;
import dev.neonedge.core.gui.widget.Header;
import dev.neonedge.core.gui.widget.Note;
import dev.neonedge.core.gui.widget.Slider;
import dev.neonedge.core.gui.widget.TextField;
import dev.neonedge.core.gui.widget.Toggle;
import dev.neonedge.core.gui.widget.Widget;

import java.util.ArrayList;
import java.util.List;

public final class SoundPage {
    private static final List<String> VANILLA = List.of(
            "minecraft:entity.player.levelup", "minecraft:entity.experience_orb.pickup",
            "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.lightning_bolt.impact",
            "minecraft:entity.generic.explode", "minecraft:block.amethyst_block.break",
            "minecraft:block.anvil.land", "minecraft:block.note_block.pling",
            "minecraft:entity.firework_rocket.blast", "minecraft:item.trident.thunder",
            "minecraft:entity.wither.spawn", "minecraft:ui.toast.challenge_complete");

    private SoundPage() {
    }

    public static List<Column> build(ClientGui g) {
        ModConfig.Sounds s = g.config().sounds;
        List<Widget> left = new ArrayList<>();
        left.add(new Header("Suara kill"));
        left.add(new Toggle("Suara aktif", () -> s.enabled, v -> s.enabled = v));
        left.add(new Slider("Volume", 0f, 1f, 0.05f, () -> s.volume, v -> s.volume = v, Slider.percent()));
        left.add(new Slider("Pitch", 0.5f, 2f, 0.05f, () -> s.pitch, v -> s.pitch = v, Slider.times()));
        left.add(new Dropdown<>(g, "Suara utama", List.of(KillSound.values()), v -> v.label, s.killSound,
                v -> s.killSound = v));
        left.add(new Buttons(Buttons.primary("Dengarkan", () -> {
            SoundRequest request = g.host().engine().soundPreview(s.killSound);
            if (request != null) g.host().playSound(request);
            else g.toast("Suara dimatikan atau kosong");
        })));
        left.add(new Toggle("Tambah suara khas tiap efek", () -> s.layerEffectSounds, v -> s.layerEffectSounds = v));
        left.add(new Toggle("Suara combo", () -> s.comboSound, v -> s.comboSound = v));

        List<Widget> right = new ArrayList<>();
        right.add(new Header("Suara vanilla"));
        right.add(new Dropdown<>(g, "Pilih suara vanilla", VANILLA, v -> v.replace("minecraft:", ""),
                s.vanillaSound, v -> {
            s.vanillaSound = v;
            s.killSound = KillSound.VANILLA;
        }));
        right.add(new TextField(g, "ID suara (bisa diketik)", s.vanillaSound, v -> s.vanillaSound = v, 80));
        right.add(new Header("Suara sendiri (.ogg)"));
        List<String> files = ClientGui.listFiles(g.configs().soundsDir(), ".ogg");
        right.add(new Dropdown<>(g, "File .ogg", files, v -> v,
                s.customFile.isEmpty() ? null : s.customFile, v -> useCustom(g, v)));
        right.add(new Buttons(Buttons.of("Buka folder suara",
                () -> g.host().openFolder(g.configs().soundsDir()))));
        right.add(new Note("Format OGG Vorbis; gunakan mono agar suara berposisi. Setelah memilih file, klik Terapkan."
                + " File .ogg juga bisa diseret ke jendela game."));

        return List.of(new Column("sound.left", 1, true, left), new Column("sound.right", 1, true, right));
    }

    public static void useCustom(ClientGui g, String file) {
        ModConfig.Sounds s = g.config().sounds;
        s.customFile = file;
        s.killSound = KillSound.CUSTOM;
    }
}
