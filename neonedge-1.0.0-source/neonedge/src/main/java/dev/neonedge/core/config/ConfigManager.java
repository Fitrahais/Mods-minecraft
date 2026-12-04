package dev.neonedge.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Mengelola profil konfigurasi di {@code config/neonedge}:
 * <pre>
 *   state.json      profil yang sedang aktif
 *   profiles/       satu file JSON per profil
 *   exports/        hasil export
 *   imports/        taruh file config yang mau diimport di sini
 *   textures/       PNG custom
 *   sounds/         suara .ogg custom
 * </pre>
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final long MAX_CONFIG_BYTES = 1_000_000;
    public static final String DEFAULT_PROFILE = "default";

    private final Path root;
    private String activeProfile = DEFAULT_PROFILE;
    private ModConfig config = ModConfig.createDefault();
    private String lastMessage = "";

    private static final class State {
        String activeProfile = DEFAULT_PROFILE;
        String appliedSignature = "";
        int totalKills = 0;
        int bestCombo = 0;
    }

    private State state = new State();

    public ConfigManager(Path root) {
        this.root = root;
    }

    public Path root() { return root; }
    public Path profilesDir() { return root.resolve("profiles"); }
    public Path exportsDir() { return root.resolve("exports"); }
    public Path importsDir() { return root.resolve("imports"); }
    public Path texturesDir() { return root.resolve("textures"); }
    public Path soundsDir() { return root.resolve("sounds"); }
    public ModConfig config() { return config; }
    public String activeProfile() { return activeProfile; }
    /** Pesan peringatan terakhir (mis. file rusak), kosong bila tidak ada. */
    public String lastMessage() { return lastMessage; }

    public String appliedSignature() { return state.appliedSignature; }
    public int totalKills() { return state.totalKills; }
    public int bestCombo() { return state.bestCombo; }

    public void setAppliedSignature(String signature) {
        state.appliedSignature = signature;
        saveState();
    }

    public void setStats(int totalKills, int bestCombo) {
        state.totalKills = totalKills;
        state.bestCombo = bestCombo;
    }

    /** Membuat folder yang diperlukan lalu memuat profil aktif. */
    public void init() {
        try {
            for (Path dir : List.of(profilesDir(), exportsDir(), importsDir(), texturesDir(), soundsDir())) {
                Files.createDirectories(dir);
            }
        } catch (IOException e) {
            lastMessage = "Tidak bisa membuat folder config: " + e.getMessage();
        }
        Path stateFile = root.resolve("state.json");
        if (Files.isRegularFile(stateFile)) {
            try {
                State loaded = GSON.fromJson(Files.readString(stateFile), State.class);
                if (loaded != null) state = loaded;
            } catch (IOException | JsonParseException e) {
                lastMessage = "state.json rusak, memakai default";
            }
        }
        if (state.appliedSignature == null) state.appliedSignature = "";
        activeProfile = sanitizeName(state.activeProfile);
        load();
        if (!Files.exists(profileFile(activeProfile))) save();
    }

    /** Memuat ulang profil aktif dari disk. File rusak dicadangkan ke *.bak. */
    public boolean load() {
        Path file = profileFile(activeProfile);
        if (!Files.isRegularFile(file)) {
            config = ModConfig.createDefault();
            return false;
        }
        try {
            config = read(file);
            return true;
        } catch (IOException | JsonParseException e) {
            lastMessage = "Profil '" + activeProfile + "' rusak, dicadangkan ke .bak";
            try {
                Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                lastMessage = "Profil '" + activeProfile + "' rusak dan gagal dicadangkan";
            }
            config = ModConfig.createDefault();
            return false;
        }
    }

    public boolean save() {
        try {
            config.sanitize();
            write(profileFile(activeProfile), GSON.toJson(config));
            saveState();
            return true;
        } catch (IOException e) {
            lastMessage = "Gagal menyimpan: " + e.getMessage();
            return false;
        }
    }

    public void saveState() {
        try {
            state.activeProfile = activeProfile;
            write(root.resolve("state.json"), GSON.toJson(state));
        } catch (IOException e) {
            lastMessage = "Gagal menyimpan state: " + e.getMessage();
        }
    }

    public void reset() {
        config = ModConfig.createDefault();
        save();
    }

    public List<String> profiles() {
        List<String> names = listJson(profilesDir());
        if (!names.contains(activeProfile)) names.add(activeProfile);
        names.sort(String::compareToIgnoreCase);
        return names;
    }

    /** Menyimpan profil sekarang lalu pindah ke profil lain. */
    public boolean switchProfile(String name) {
        String clean = sanitizeName(name);
        if (clean.equals(activeProfile)) return true;
        if (!Files.isRegularFile(profileFile(clean))) return false;
        save();
        activeProfile = clean;
        load();
        saveState();
        return true;
    }

    /** Membuat profil baru sebagai salinan pengaturan sekarang, lalu mengaktifkannya. */
    public String createProfile(String name) {
        String unique = uniqueName(profilesDir(), sanitizeName(name));
        save();
        activeProfile = unique;
        save();
        return unique;
    }

    public boolean deleteProfile(String name) {
        String clean = sanitizeName(name);
        List<String> all = profiles();
        if (all.size() <= 1 || !all.contains(clean)) return false;
        try {
            Files.deleteIfExists(profileFile(clean));
        } catch (IOException e) {
            lastMessage = "Gagal menghapus: " + e.getMessage();
            return false;
        }
        if (clean.equals(activeProfile)) {
            all.remove(clean);
            activeProfile = all.get(0);
            load();
            saveState();
        }
        return true;
    }

    /** Menulis profil aktif ke folder exports. Mengembalikan path file, atau null bila gagal. */
    public Path exportConfig() {
        String name = uniqueName(exportsDir(), activeProfile);
        Path target = exportsDir().resolve(name + ".json");
        try {
            config.sanitize();
            write(target, GSON.toJson(config));
            return target;
        } catch (IOException e) {
            lastMessage = "Gagal export: " + e.getMessage();
            return null;
        }
    }

    public List<String> importableConfigs() {
        List<String> names = listJson(importsDir());
        names.sort(String::compareToIgnoreCase);
        return names;
    }

    /** Mengimport file dari folder imports sebagai profil baru. */
    public String importConfig(String fileName) {
        return importFile(importsDir().resolve(sanitizeName(fileName) + ".json"));
    }

    /** Mengimport file config dari mana saja (mis. drag-and-drop). Null bila tidak valid. */
    public String importFile(Path source) {
        try {
            ModConfig imported = read(source);
            String base = source.getFileName().toString().replaceFirst("(?i)\\.json$", "");
            String unique = uniqueName(profilesDir(), sanitizeName(base));
            save();
            config = imported;
            activeProfile = unique;
            save();
            return unique;
        } catch (IOException | JsonParseException e) {
            lastMessage = "File config tidak valid: " + e.getMessage();
            return null;
        }
    }

    private static ModConfig read(Path file) throws IOException {
        if (Files.size(file) > MAX_CONFIG_BYTES) throw new IOException("file terlalu besar");
        String json = Files.readString(file, StandardCharsets.UTF_8);
        ModConfig loaded = GSON.fromJson(json, ModConfig.class);
        if (loaded == null) throw new JsonParseException("file kosong");
        loaded.sanitize();
        return loaded;
    }

    private static void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, content, StandardCharsets.UTF_8);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path profileFile(String name) {
        return profilesDir().resolve(name + ".json");
    }

    private static List<String> listJson(Path dir) {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(dir)) return names;
        try (Stream<Path> files = Files.list(dir)) {
            files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .filter(n -> n.equals(sanitizeName(n)))
                    .forEach(names::add);
        } catch (IOException ignored) {
            // Folder tidak terbaca: anggap kosong.
        }
        return names;
    }

    private static String uniqueName(Path dir, String base) {
        String candidate = base;
        for (int i = 2; Files.exists(dir.resolve(candidate + ".json")); i++) {
            candidate = base + "-" + i;
        }
        return candidate;
    }

    /** Hanya huruf, angka, spasi, '-' dan '_' (mencegah path traversal). */
    public static String sanitizeName(String name) {
        if (name == null) return DEFAULT_PROFILE;
        String clean = name.replaceAll("[^A-Za-z0-9 _-]", "_").trim();
        if (clean.length() > 32) clean = clean.substring(0, 32).trim();
        return clean.isEmpty() ? DEFAULT_PROFILE : clean;
    }
}
