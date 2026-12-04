package dev.neonedge.mc;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.SoundRequest;
import dev.neonedge.core.gui.GuiHost;
import dev.neonedge.core.texture.PackBuilder;
import dev.neonedge.core.texture.TextureProcessor;
import dev.neonedge.core.texture.VanillaSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.InputSupplier;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

final class McHost implements GuiHost {
    private final ConfigManager configs;
    private final KillEffectEngine engine;
    private final McEffects effects;
    private final VanillaSource vanilla = path -> {
        // Selalu membaca dari pack bawaan game, bukan dari pack yang sedang aktif.
        InputSupplier<InputStream> supplier = MinecraftClient.getInstance().getDefaultResourcePack()
                .open(ResourceType.CLIENT_RESOURCES, Identifier.ofVanilla(path));
        return supplier == null ? null : supplier.get();
    };

    McHost(ConfigManager configs, KillEffectEngine engine, McEffects effects) {
        this.configs = configs;
        this.engine = engine;
        this.effects = effects;
    }

    @Override
    public ConfigManager configs() {
        return configs;
    }

    @Override
    public KillEffectEngine engine() {
        return engine;
    }

    @Override
    public long millis() {
        return System.nanoTime() / 1_000_000L;
    }

    @Override
    public VanillaSource vanilla() {
        return vanilla;
    }

    @Override
    public String applyPack() {
        MinecraftClient client = MinecraftClient.getInstance();
        Path packDir = client.runDirectory.toPath().resolve("resourcepacks").resolve(PackBuilder.PACK_FOLDER);
        try {
            PackBuilder builder = new PackBuilder(
                    new TextureProcessor(vanilla, configs.texturesDir()), configs.soundsDir());
            PackBuilder.Report report = builder.build(configs.config(), packDir);

            String id = "file/" + PackBuilder.PACK_FOLDER;
            ResourcePackManager manager = client.getResourcePackManager();
            manager.scanPacks();
            if (!manager.hasProfile(id)) return "Pack dibuat tetapi tidak terbaca oleh game";
            // Pindahkan ke prioritas teratas.
            manager.disable(id);
            manager.enable(id);
            client.options.resourcePacks.remove(id);
            client.options.resourcePacks.add(id);
            client.options.incompatibleResourcePacks.remove(id);
            client.options.write();
            client.reloadResources();

            configs.setAppliedSignature(PackBuilder.signature(
                    configs.config(), configs.texturesDir(), configs.soundsDir()));
            report.warnings().forEach(w -> NeonEdgeClient.LOGGER.warn("{}", w));
            if (!report.warnings().isEmpty()) {
                return report.warnings().size() + " peringatan: " + report.warnings().get(0);
            }
            return "Diterapkan: " + report.textures() + " texture, " + report.models() + " model";
        } catch (IOException | RuntimeException e) {
            NeonEdgeClient.LOGGER.error("Gagal menerapkan resource pack", e);
            return "Gagal menerapkan: " + e.getMessage();
        }
    }

    @Override
    public boolean testEffect(KillEffectType type) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return false;
        client.setScreen(null);
        Vec3d look = client.player.getRotationVec(1f);
        double length = Math.max(0.001, Math.sqrt(look.x * look.x + look.z * look.z));
        double x = client.player.getX() + look.x / length * 4;
        double z = client.player.getZ() + look.z / length * 4;
        engine.preview(x, client.player.getY(), z, type).forEach(effects::play);
        return true;
    }

    @Override
    public void playSound(SoundRequest request) {
        effects.play(request);
    }

    @Override
    public void openFolder(Path folder) {
        Util.getOperatingSystem().open(folder.toFile());
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(null);
    }
}
