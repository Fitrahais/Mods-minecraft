package dev.neonedge.core.texture;

import dev.neonedge.core.config.ModConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Menghasilkan texture akhir untuk satu target, dipakai oleh preview dan pembuat pack. */
public final class TextureProcessor {
    /** Jumlah frame untuk animasi buatan. */
    public static final int ANIMATION_FRAMES = 16;
    private static final int MAX_ANIMATED_SIDE = 256;

    private final VanillaSource vanilla;
    private final Path importDir;

    public TextureProcessor(VanillaSource vanilla, Path importDir) {
        this.vanilla = vanilla;
        this.importDir = importDir;
    }

    /**
     * @param path     path vanilla yang diganti
     * @param image    hasil akhir (strip vertikal bila beranimasi)
     * @param frames   jumlah frame
     * @param mcmeta   isi file .mcmeta atau null
     * @param warnings catatan untuk pengguna
     */
    public record Result(String path, Pixels image, int frames, String mcmeta, List<String> warnings) {
    }

    /** Path kandidat pertama yang benar-benar ada di vanilla, atau null. */
    public String resolvePath(TextureTarget target) throws IOException {
        for (String path : target.paths()) {
            try (InputStream in = vanilla.open(path)) {
                if (in != null) return path;
            }
        }
        return null;
    }

    public Pixels loadVanilla(String path) throws IOException {
        try (InputStream in = vanilla.open(path)) {
            return in == null ? null : PngIO.read(in);
        }
    }

    /** True bila pengaturan ini mengubah target dibanding vanilla. */
    public static boolean changes(ModConfig.ItemSettings s, TextureTarget target) {
        return s.imports.containsKey(target.key())
                || s.style != TextureStyle.VANILLA
                || s.tintStrength > 0f
                || (s.glow && target.animatable() && !target.key().startsWith("block_"))
                || (s.animation != TextureAnim.NONE && target.animatable());
    }

    /** Null bila target tidak ada di versi game ini. */
    public Result process(TextureTarget target, ModConfig.ItemSettings s) throws IOException {
        String path = resolvePath(target);
        if (path == null) return null;
        List<String> warnings = new ArrayList<>();
        Pixels base = loadVanilla(path);
        String vanillaMeta = readText(path + ".mcmeta");
        boolean imported = false;

        String importName = s.imports.get(target.key());
        if (importName != null) {
            Path file = safeImport(importName);
            if (file != null && Files.isRegularFile(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    Pixels custom = PngIO.read(in);
                    if (!target.animatable() && (long) custom.width * base.height != (long) custom.height * base.width) {
                        warnings.add(importName + ": rasio harus " + base.width + "x" + base.height + ", diabaikan");
                    } else {
                        base = custom;
                        vanillaMeta = null;
                        imported = true;
                    }
                } catch (IOException e) {
                    warnings.add(importName + ": " + e.getMessage());
                }
            } else {
                warnings.add(importName + ": file tidak ditemukan");
            }
        }

        // Tentukan apakah gambar dasar adalah strip animasi.
        boolean strip = target.animatable() && base.height > base.width && base.height % base.width == 0;
        int baseFrames = strip ? base.height / base.width : 1;
        if (target.animatable() && base.height != base.width && !strip) {
            warnings.add(target.label() + ": gambar tidak persegi, bisa tampak gepeng");
        }
        int frameHeight = base.height / baseFrames;
        int accent = s.tintColor;

        // Import dipakai apa adanya; style hanya berlaku untuk texture vanilla.
        TextureStyle style = imported ? TextureStyle.VANILLA : s.style;
        boolean glow = s.glow && target.animatable() && !target.key().startsWith("block_");
        boolean animate = s.animation != TextureAnim.NONE && target.animatable();
        if (animate && base.width > MAX_ANIMATED_SIDE) {
            warnings.add(target.label() + ": animasi dilewati untuk texture di atas " + MAX_ANIMATED_SIDE + "px");
            animate = false;
        }

        List<Pixels> frames = new ArrayList<>();
        for (int i = 0; i < baseFrames; i++) {
            Pixels f = base.frame(i, frameHeight);
            f = ImageOps.style(f, style, accent);
            f = ImageOps.tint(f, s.tintColor, s.tintStrength);
            if (glow) f = ImageOps.outlineGlow(f, accent);
            frames.add(f);
        }

        String mcmeta = vanillaMeta;
        if (animate) {
            if (baseFrames == 1) {
                Pixels single = frames.get(0);
                frames.clear();
                for (int i = 0; i < ANIMATION_FRAMES; i++) {
                    frames.add(ImageOps.animate(single, s.animation, i / (float) ANIMATION_FRAMES, accent));
                }
                mcmeta = animationMeta(Math.max(1, Math.round(2f / s.animationSpeed)));
            } else {
                for (int i = 0; i < baseFrames; i++) {
                    frames.set(i, ImageOps.animate(frames.get(i), s.animation, i / (float) baseFrames, accent));
                }
                if (mcmeta == null) mcmeta = animationMeta(Math.max(1, Math.round(2f / s.animationSpeed)));
            }
        } else if (strip && mcmeta == null) {
            mcmeta = animationMeta(2);
        }

        Pixels out = new Pixels(base.width, frameHeight * frames.size());
        for (int i = 0; i < frames.size(); i++) {
            System.arraycopy(frames.get(i).argb, 0, out.argb, i * base.width * frameHeight, base.width * frameHeight);
        }
        return new Result(path, out, frames.size(), mcmeta, warnings);
    }

    private static String animationMeta(int frameTime) {
        return "{\"animation\":{\"frametime\":" + frameTime + ",\"interpolate\":true}}";
    }

    /** Menolak nama file yang keluar dari folder import. */
    public Path safeImport(String name) {
        Path file = importDir.resolve(name).normalize();
        return file.getParent() != null && file.getParent().equals(importDir.normalize()) ? file : null;
    }

    private String readText(String path) throws IOException {
        try (InputStream in = vanilla.open(path)) {
            return in == null ? null : new String(in.readNBytes(65536), java.nio.charset.StandardCharsets.UTF_8);
        }
    }
}
