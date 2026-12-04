package dev.neonedge.test;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.effect.ComboTracker;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.SoundRequest;
import dev.neonedge.core.gui.GuiHost;
import dev.neonedge.core.texture.PackBuilder;
import dev.neonedge.core.texture.Pixels;
import dev.neonedge.core.texture.PngIO;
import dev.neonedge.core.texture.TextureProcessor;
import dev.neonedge.core.texture.VanillaSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

/** Pengganti Minecraft untuk tes: asset tiruan dan host GUI palsu. */
final class FakeGame implements GuiHost {
    final ConfigManager configs;
    final KillEffectEngine engine;
    final Path packDir;
    long time = 10_000;
    int sounds;
    int tests;
    boolean closed;

    FakeGame(Path root) {
        configs = new ConfigManager(root.resolve("config"));
        configs.init();
        engine = new KillEffectEngine(configs::config, new ComboTracker(0, 0));
        packDir = root.resolve("resourcepacks").resolve(PackBuilder.PACK_FOLDER);
    }

    /** Gambar tiruan (bukan asset Minecraft) dengan ukuran yang mirip aslinya. */
    static final VanillaSource VANILLA = path -> {
        if (path.endsWith(".mcmeta")) {
            return path.contains("respawn_anchor_top.png")
                    ? new ByteArrayInputStream("{\"animation\":{\"frametime\":4}}".getBytes()) : null;
        }
        if (path.equals("textures/entity/trident/trident.png") || path.contains("broken_elytra")) return null;
        if (!path.startsWith("textures/")) return null;
        Pixels image;
        if (path.contains("textures/entity/")) {
            image = filled(64, 32);
        } else if (path.contains("respawn_anchor_top.png")) {
            image = filled(16, 64);
        } else if (path.contains("textures/block/")) {
            image = filled(16, 16);
        } else {
            image = sprite();
        }
        try {
            return new ByteArrayInputStream(PngIO.write(image));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };

    private static Pixels filled(int w, int h) {
        Pixels p = new Pixels(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = 50 + ((x * 7 + y * 13) % 9) * 18 + (x % 8 == 0 || y % 8 == 0 ? -30 : 0);
                p.set(x, y, 0xFF000000 | (v / 2 << 16) | (v / 3 << 8) | v);
            }
        }
        return p;
    }

    /** Bentuk pedang sederhana. */
    private static Pixels sprite() {
        Pixels p = new Pixels(16, 16);
        for (int i = 0; i < 10; i++) {
            int x = 5 + i, y = 10 - i;
            p.set(x, y, 0xFF7BE8E0);
            if (x + 1 < 16) p.set(x + 1, y, 0xFF2CA8A0);
            if (y - 1 >= 0) p.set(x, y - 1, 0xFFC8FFF8);
        }
        for (int i = -2; i <= 2; i++) p.set(5 + i, 10 + i, 0xFF1D6E68);
        for (int i = 1; i <= 3; i++) {
            p.set(5 - i, 10 + i, 0xFF8A5A2B);
            p.set(5 - i, 11 + i < 16 ? 11 + i : 15, 0xFF5A3A1B);
        }
        return p;
    }

    @Override
    public ConfigManager configs() { return configs; }

    @Override
    public KillEffectEngine engine() { return engine; }

    @Override
    public long millis() { return time; }

    @Override
    public VanillaSource vanilla() { return VANILLA; }

    @Override
    public String applyPack() {
        try {
            PackBuilder builder = new PackBuilder(new TextureProcessor(VANILLA, configs.texturesDir()), configs.soundsDir());
            PackBuilder.Report report = builder.build(configs.config(), packDir);
            configs.setAppliedSignature(PackBuilder.signature(configs.config(), configs.texturesDir(), configs.soundsDir()));
            return "Diterapkan: " + report.textures() + " texture";
        } catch (IOException e) {
            return "Gagal: " + e.getMessage();
        }
    }

    @Override
    public boolean testEffect(KillEffectType type) {
        tests++;
        return true;
    }

    @Override
    public void playSound(SoundRequest request) { sounds++; }

    @Override
    public void openFolder(Path folder) { }

    @Override
    public void close() { closed = true; }
}
