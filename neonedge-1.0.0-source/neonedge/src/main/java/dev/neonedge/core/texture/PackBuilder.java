package dev.neonedge.core.texture;

import com.google.gson.Gson;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.KillSound;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Menulis resource pack berdasarkan konfigurasi. Game cukup me-reload resource,
 * tanpa restart. Pack ini memakai sistem resource vanilla sehingga tidak bentrok
 * dengan mod renderer.
 */
public final class PackBuilder {
    /** Format resource pack Minecraft 1.21.11. */
    public static final int PACK_FORMAT = 75;
    public static final String PACK_FOLDER = "NeonEdge-Generated";
    private static final String MARKER = ".neonedge-generated";

    private final TextureProcessor processor;
    private final Path soundDir;

    public PackBuilder(TextureProcessor processor, Path soundDir) {
        this.processor = processor;
        this.soundDir = soundDir;
    }

    public record Report(int textures, int models, List<String> warnings) {
        public boolean isEmpty() {
            return textures == 0 && models == 0;
        }
    }

    public Report build(ModConfig config, Path packDir) throws IOException {
        prepare(packDir);
        write(packDir.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"NeonEdge (dibuat otomatis)\","
                + "\"min_format\":" + PACK_FORMAT + ",\"max_format\":" + PACK_FORMAT + "}}");
        List<String> warnings = new ArrayList<>();
        int textures = 0;
        int models = 0;

        if (config.general.texturesEnabled) {
            for (CatalogItem item : ItemCatalog.all()) {
                ModConfig.ItemSettings s = config.items.get(item.id());
                if (s == null || !s.enabled) continue;
                for (TextureTarget target : item.targets()) {
                    if (!TextureProcessor.changes(s, target)) continue;
                    try {
                        TextureProcessor.Result result = processor.process(target, s);
                        if (result == null) {
                            warnings.add(item.name() + " / " + target.label() + ": texture vanilla tidak ditemukan");
                            continue;
                        }
                        warnings.addAll(result.warnings());
                        Path file = packDir.resolve("assets/minecraft").resolve(result.path());
                        write(file, PngIO.write(result.image()));
                        if (result.mcmeta() != null) {
                            write(file.resolveSibling(file.getFileName() + ".mcmeta"), result.mcmeta());
                        }
                        textures++;
                    } catch (IOException | IllegalArgumentException e) {
                        warnings.add(item.name() + " / " + target.label() + ": " + e.getMessage());
                    }
                }
                models += writeModels(item, s, packDir);
            }
        }
        writeCustomSound(config, packDir, warnings);
        return new Report(textures, models, warnings);
    }

    private int writeModels(CatalogItem item, ModConfig.ItemSettings s, Path packDir) throws IOException {
        if (!item.modelVariants().contains(s.model) || s.model == ModelVariant.DEFAULT) return 0;
        Path modelFile = packDir.resolve("assets/minecraft/models/item/" + item.id() + ".json");
        if (s.model == ModelVariant.CRYSTAL_3D) {
            write(modelFile, ModelFactory.crystal3d(s.glow));
            int accent = s.tintStrength > 0 || s.style != TextureStyle.VANILLA ? s.tintColor : 0xE85CFF;
            writeCrystalTexture(packDir, "crystal_core", crystalFacet(accent), s, accent);
            writeCrystalTexture(packDir, "crystal_frame", crystalFacet(Colors.mix(accent, 0xFFFFFF, 0.55f)), s, accent);
        } else {
            write(modelFile, ModelFactory.sword(item.id(), s.model.bladeScale(s.modelLength)));
        }
        return 1;
    }

    private void writeCrystalTexture(Path packDir, String name, Pixels base, ModConfig.ItemSettings s, int accent)
            throws IOException {
        Path file = packDir.resolve("assets/neonedge/textures/item/" + name + ".png");
        if (s.animation == TextureAnim.NONE) {
            write(file, PngIO.write(base));
            return;
        }
        int n = TextureProcessor.ANIMATION_FRAMES;
        Pixels strip = new Pixels(16, 16 * n);
        for (int i = 0; i < n; i++) {
            Pixels frame = ImageOps.animate(base, s.animation, i / (float) n, accent);
            System.arraycopy(frame.argb, 0, strip.argb, i * 256, 256);
        }
        write(file, PngIO.write(strip));
        write(file.resolveSibling(name + ".png.mcmeta"), "{\"animation\":{\"frametime\":"
                + Math.max(1, Math.round(2f / s.animationSpeed)) + ",\"interpolate\":true}}");
    }

    /** Permukaan permata 16x16 berfaset. */
    static Pixels crystalFacet(int color) {
        Pixels p = new Pixels(16, 16);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int facet = ((x + y) / 3 + (x - y + 16) / 4) % 4;
                int rgb = switch (facet) {
                    case 0 -> Colors.mix(color, 0x000000, 0.45f);
                    case 1 -> Colors.mix(color, 0x000000, 0.2f);
                    case 2 -> color;
                    default -> Colors.mix(color, 0xFFFFFF, 0.45f);
                };
                if ((x + y) % 11 == 0) rgb = Colors.mix(rgb, 0xFFFFFF, 0.6f);
                p.set(x, y, 0xFF000000 | rgb);
            }
        }
        return p;
    }

    private void writeCustomSound(ModConfig config, Path packDir, List<String> warnings) throws IOException {
        if (config.sounds.killSound != KillSound.CUSTOM || config.sounds.customFile.isBlank()) return;
        Path source = soundDir.resolve(config.sounds.customFile).normalize();
        if (!soundDir.normalize().equals(source.getParent()) || !Files.isRegularFile(source)) {
            warnings.add("Suara custom tidak ditemukan: " + config.sounds.customFile);
            return;
        }
        byte[] header = new byte[4];
        try (var in = Files.newInputStream(source)) {
            if (in.readNBytes(header, 0, 4) != 4 || !new String(header, StandardCharsets.US_ASCII).equals("OggS")) {
                warnings.add("Suara custom harus berformat OGG Vorbis");
                return;
            }
        }
        Path target = packDir.resolve("assets/neonedge/sounds/custom/kill.ogg");
        Files.createDirectories(target.getParent());
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        write(packDir.resolve("assets/neonedge/sounds.json"),
                "{\"kill.custom\":{\"sounds\":[\"neonedge:custom/kill\"]}}");
    }

    /**
     * Sidik jari semua pengaturan yang butuh reload resource. Dipakai GUI untuk
     * menampilkan "perubahan belum diterapkan".
     */
    public static String signature(ModConfig config, Path importDir, Path soundDir) {
        Gson gson = new Gson();
        StringBuilder sb = new StringBuilder();
        sb.append(config.general.texturesEnabled).append(';');
        if (config.general.texturesEnabled) {
            for (Map.Entry<String, ModConfig.ItemSettings> e : new TreeMap<>(config.items).entrySet()) {
                ModConfig.ItemSettings s = e.getValue();
                if (!s.enabled || ItemCatalog.get(e.getKey()) == null) continue;
                sb.append(e.getKey()).append('=').append(s.style).append(gson.toJson(new TreeMap<>(s.imports)))
                        .append(s.tintColor).append(',').append(s.tintStrength).append(s.animation)
                        .append(s.animationSpeed).append(s.model).append(s.modelLength).append(s.glow);
                for (String file : new TreeMap<>(s.imports).values()) sb.append(stamp(importDir.resolve(file)));
                sb.append(';');
            }
        }
        if (config.sounds.killSound == KillSound.CUSTOM && !config.sounds.customFile.isBlank()) {
            sb.append(config.sounds.customFile).append(stamp(soundDir.resolve(config.sounds.customFile)));
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String stamp(Path file) {
        try {
            return "@" + Files.getLastModifiedTime(file).toMillis() + ":" + Files.size(file);
        } catch (IOException e) {
            return "@missing";
        }
    }

    /** Mengosongkan pack lama. Folder yang bukan buatan mod ini tidak pernah dihapus. */
    private static void prepare(Path packDir) throws IOException {
        if (Files.exists(packDir)) {
            if (!Files.exists(packDir.resolve(MARKER))) {
                try (Stream<Path> content = Files.list(packDir)) {
                    if (content.findAny().isPresent()) {
                        throw new IOException("Folder " + packDir.getFileName() + " sudah ada dan bukan buatan mod");
                    }
                }
            }
            Path assets = packDir.resolve("assets");
            if (Files.isDirectory(assets) && !Files.isSymbolicLink(assets)) {
                try (Stream<Path> walk = Files.walk(assets)) {
                    for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
                }
            }
        }
        Files.createDirectories(packDir);
        write(packDir.resolve(MARKER), "Folder ini dibuat otomatis oleh NeonEdge. Isinya ditimpa setiap Apply.");
    }

    private static void write(Path file, String content) throws IOException {
        write(file, content.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(Path file, byte[] data) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, data);
    }
}
