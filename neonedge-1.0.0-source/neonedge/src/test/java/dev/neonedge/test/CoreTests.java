package dev.neonedge.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.config.GraphicsPreset;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.ComboTracker;
import dev.neonedge.core.effect.EffectShapes;
import dev.neonedge.core.effect.KillDetector;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.KillSound;
import dev.neonedge.core.effect.Particle;
import dev.neonedge.core.effect.ParticleScheduler;
import dev.neonedge.core.effect.ShapeType;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.Hud;
import dev.neonedge.core.gui.PageId;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.ItemCatalog;
import dev.neonedge.core.texture.ModelVariant;
import dev.neonedge.core.texture.PackBuilder;
import dev.neonedge.core.texture.Pixels;
import dev.neonedge.core.texture.PngIO;
import dev.neonedge.core.texture.TextureAnim;
import dev.neonedge.core.texture.TextureProcessor;
import dev.neonedge.core.texture.TextureStyle;
import dev.neonedge.core.texture.TextureTarget;
import dev.neonedge.core.texture.UseAnimation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** Tes logika inti tanpa framework. Argumen opsional: folder untuk render preview GUI. */
public final class CoreTests {
    private static int checks;
    private static final List<String> failures = new ArrayList<>();

    private interface Body {
        void run(Path temp) throws Exception;
    }

    public static void main(String[] args) throws Exception {
        test("config: default, simpan, muat", CoreTests::configRoundTrip);
        test("config: file rusak dan nilai di luar batas", CoreTests::configRobustness);
        test("config: profil, export, import", CoreTests::profiles);
        test("katalog item", CoreTests::catalog);
        test("png: grayscale tanpa pergeseran gamma", CoreTests::png);
        test("pack: semua item, semua style", CoreTests::packAll);
        test("pack: import, keamanan, signature", CoreTests::packSafety);
        test("deteksi kill", CoreTests::killDetection);
        test("combo", CoreTests::combo);
        test("partikel dan preset", CoreTests::particles);
        test("engine kill effect", CoreTests::engine);
        test("animasi senjata", CoreTests::useAnimation);
        test("gui: semua halaman dan ukuran layar", CoreTests::guiPages);
        test("gui: interaksi", CoreTests::guiInteraction);
        test("gui: 40.000 input acak", CoreTests::guiFuzz);
        if (args.length > 0) render(Path.of(args[0]));

        System.out.println();
        System.out.println(checks + " pemeriksaan, " + failures.size() + " gagal");
        failures.forEach(f -> System.out.println("  GAGAL " + f));
        if (!failures.isEmpty()) System.exit(1);
    }

    private static void test(String name, Body body) throws IOException {
        Path temp = Files.createTempDirectory("neonedge");
        int before = failures.size();
        try {
            body.run(temp);
        } catch (Throwable e) {
            failures.add(name + ": " + e);
            e.printStackTrace();
        } finally {
            delete(temp);
        }
        System.out.println((failures.size() == before ? "OK    " : "GAGAL ") + name);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) failures.add(message);
    }

    private static void delete(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }

    private static void configRoundTrip(Path temp) {
        ConfigManager a = new ConfigManager(temp);
        a.init();
        check(!a.config().effect(KillEffectType.BLOOD).enabled, "blood harus mati secara default");
        check(a.config().effect(KillEffectType.LIGHTNING).enabled, "lightning aktif default");
        a.config().item("diamond_sword").enabled = true;
        a.config().item("diamond_sword").style = TextureStyle.FROST;
        a.config().item("diamond_sword").imports.put("diamond_sword", "a.png");
        a.config().particles.preset = GraphicsPreset.HIGH;
        a.setStats(12, 4);
        check(a.save(), "save");
        ConfigManager b = new ConfigManager(temp);
        b.init();
        check(b.config().item("diamond_sword").style == TextureStyle.FROST, "style tersimpan");
        check("a.png".equals(b.config().item("diamond_sword").imports.get("diamond_sword")), "import tersimpan");
        check(b.config().particles.preset == GraphicsPreset.HIGH, "preset tersimpan");
        check(b.totalKills() == 12 && b.bestCombo() == 4, "statistik tersimpan");
        b.reset();
        check(b.config().particles.preset == GraphicsPreset.MEDIUM, "reset");
    }

    private static void configRobustness(Path temp) throws IOException {
        Files.createDirectories(temp.resolve("profiles"));
        Files.writeString(temp.resolve("profiles/default.json"), "{ ini bukan json");
        ConfigManager m = new ConfigManager(temp);
        m.init();
        check(Files.exists(temp.resolve("profiles/default.json.bak")), "file rusak dicadangkan");
        check(!m.lastMessage().isEmpty(), "ada pesan peringatan");
        Files.writeString(temp.resolve("profiles/default.json"),
                "{\"general\":null,\"sounds\":{\"volume\":99,\"killSound\":\"TIDAK_ADA\"},"
                        + "\"items\":{\"x\":null,\"y\":{\"handScale\":-3,\"style\":null}},"
                        + "\"kill\":{\"effects\":{\"SOUL\":{\"intensity\":500},\"BUKAN_EFEK\":{}}}}");
        check(m.load(), "file parsial dimuat");
        check(m.config().general != null && m.config().sounds.volume == 1f, "clamp volume");
        check(m.config().sounds.killSound == KillSound.ZAP, "enum tidak dikenal diperbaiki");
        check(!m.config().items.containsKey("x"), "entri null dibuang");
        check(m.config().item("y").handScale == 0.4f && m.config().item("y").style == TextureStyle.VANILLA, "item diperbaiki");
        check(m.config().effect(KillEffectType.SOUL).intensity == 2f, "clamp intensitas");
        check(m.config().kill.effects.size() == KillEffectType.values().length, "semua efek ada");
        Files.writeString(temp.resolve("state.json"), "{\"activeProfile\":\"../../etc/x\"}");
        ConfigManager other = new ConfigManager(temp);
        other.init();
        check(!other.activeProfile().contains(".") && !other.activeProfile().contains("/"), "nama profil dibersihkan");
    }

    private static void profiles(Path temp) throws IOException {
        ConfigManager m = new ConfigManager(temp);
        m.init();
        m.config().hud.enabled = false;
        String name = m.createProfile("Crystal PvP");
        check(name.equals("Crystal PvP"), "buat profil");
        check(m.createProfile("Crystal PvP").equals("Crystal PvP-2"), "nama unik");
        m.config().hud.enabled = true;
        check(m.switchProfile("default") && !m.config().hud.enabled, "pindah profil memuat isi");
        check(!m.switchProfile("tidak ada"), "profil tidak ada ditolak");
        check(m.profiles().size() == 3, "daftar profil");
        Path exported = m.exportConfig();
        check(exported != null && Files.exists(exported), "export");
        Files.copy(exported, m.importsDir().resolve("teman.json"));
        check("teman".equals(m.importConfig("teman")), "import");
        check(!m.config().hud.enabled, "isi import benar");
        Path bad = temp.resolve("rusak.json");
        Files.writeString(bad, "[1,2");
        check(m.importFile(bad) == null && m.activeProfile().equals("teman"), "import rusak ditolak");
        check(m.deleteProfile("teman") && !m.profiles().contains("teman"), "hapus profil aktif");
        for (String p : m.profiles()) m.deleteProfile(p);
        check(m.profiles().size() == 1, "profil terakhir dipertahankan");
        check(ConfigManager.sanitizeName("  ").equals("default"), "nama kosong");
    }

    private static void catalog(Path temp) {
        Set<String> keys = new HashSet<>();
        Set<String> paths = new HashSet<>();
        for (CatalogItem item : ItemCatalog.all()) {
            check(!item.targets().isEmpty() && !item.itemIds().isEmpty(), item.id() + " lengkap");
            for (TextureTarget t : item.targets()) {
                check(keys.add(t.key()), "kunci unik " + t.key());
                check(paths.add(t.paths().get(0)), "path unik " + t.paths().get(0));
            }
        }
        for (String required : new String[]{"end_crystal", "respawn_anchor", "netherite_sword", "netherite_spear",
                "trident", "totem_of_undying", "shield", "netherite_axe", "netherite_pickaxe", "netherite_armor",
                "elytra", "golden_apple"}) {
            check(ItemCatalog.get(required) != null, "item wajib " + required);
        }
        check(ItemCatalog.byItemId("diamond_boots").id().equals("diamond_armor"), "pemetaan armor");
        check(ItemCatalog.byItemId("enchanted_golden_apple").id().equals("golden_apple"), "pemetaan apel");
        check(ItemCatalog.byItemId("dirt") == null, "item tak terdaftar");
    }

    private static void png(Path temp) throws IOException {
        BufferedImage gray = new BufferedImage(2, 1, BufferedImage.TYPE_BYTE_GRAY);
        gray.getRaster().setSample(0, 0, 0, 128);
        gray.getRaster().setSample(1, 0, 0, 40);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(gray, "png", out);
        Pixels p = PngIO.read(new ByteArrayInputStream(out.toByteArray()));
        check((p.get(0, 0) & 255) == 128 && (p.get(1, 0) & 255) == 40, "nilai grayscale asli");
        Pixels src = new Pixels(3, 2, new int[]{0xFF112233, 0x80445566, 0, -1, 0xFF000000, 0x01FFFFFF});
        Pixels back = PngIO.read(new ByteArrayInputStream(PngIO.write(src)));
        check(java.util.Arrays.equals(src.argb, back.argb), "roundtrip ARGB");
        try {
            PngIO.read(new ByteArrayInputStream("bukan gambar".getBytes()));
            check(false, "file bukan PNG harus ditolak");
        } catch (IOException expected) {
            check(true, "");
        }
    }

    private static void packAll(Path temp) throws IOException {
        FakeGame game = new FakeGame(temp);
        PackBuilder builder = new PackBuilder(
                new TextureProcessor(FakeGame.VANILLA, game.configs.texturesDir()), game.configs.soundsDir());
        ModConfig c = game.configs.config();
        check(builder.build(c, game.packDir).isEmpty(), "default tidak mengubah apa pun");
        for (TextureStyle style : TextureStyle.values()) {
            for (TextureAnim anim : TextureAnim.values()) {
                for (CatalogItem item : ItemCatalog.all()) {
                    ModConfig.ItemSettings s = c.item(item.id());
                    s.enabled = true;
                    s.style = style;
                    s.animation = anim;
                    s.glow = true;
                    s.model = item.modelVariants().get(item.modelVariants().size() - 1);
                }
                PackBuilder.Report report = builder.build(c, game.packDir);
                check(report.warnings().isEmpty(), style + "/" + anim + " tanpa peringatan: " + report.warnings());
                check(report.textures() > 80 && report.models() == 8, style + " jumlah " + report.textures() + "/" + report.models());
            }
        }
        JsonObject meta = JsonParser.parseString(Files.readString(game.packDir.resolve("pack.mcmeta"))).getAsJsonObject();
        check(meta.getAsJsonObject("pack").get("min_format").getAsInt() == PackBuilder.PACK_FORMAT, "pack format");
        try (Stream<Path> files = Files.walk(game.packDir)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String n = file.getFileName().toString();
                if (n.endsWith(".json") || n.endsWith(".mcmeta")) {
                    check(JsonParser.parseString(Files.readString(file)).isJsonObject(), "JSON valid " + n);
                }
                if (n.endsWith(".png")) {
                    Pixels p = PngIO.read(Files.newInputStream(file));
                    check(p.width > 0, "PNG valid");
                    if (file.toString().contains("entity")) {
                        check(p.width == 64 && p.height == 32, "texture entity tidak dianimasikan " + n);
                    }
                }
            }
        }
        Path sword = game.packDir.resolve("assets/minecraft/textures/item/diamond_sword.png");
        check(PngIO.read(Files.newInputStream(sword)).height == 16 * TextureProcessor.ANIMATION_FRAMES, "strip animasi");
        check(Files.exists(sword.resolveSibling("diamond_sword.png.mcmeta")), "mcmeta animasi");
        check(Files.readString(game.packDir.resolve("assets/minecraft/textures/block/respawn_anchor_top.png.mcmeta"))
                .contains("\"frametime\":4"), "mcmeta vanilla dipertahankan");
        JsonObject crystal = JsonParser.parseString(
                Files.readString(game.packDir.resolve("assets/minecraft/models/item/end_crystal.json"))).getAsJsonObject();
        crystal.getAsJsonArray("elements").forEach(e -> {
            for (String side : new String[]{"from", "to"}) {
                e.getAsJsonObject().getAsJsonArray(side).forEach(v ->
                        check(v.getAsFloat() >= -16 && v.getAsFloat() <= 32, "koordinat model dalam batas"));
            }
        });
        check(Files.exists(game.packDir.resolve("assets/neonedge/textures/item/crystal_core.png")), "texture crystal");

        JsonObject longSword = JsonParser.parseString(
                Files.readString(game.packDir.resolve("assets/minecraft/models/item/iron_sword.json"))).getAsJsonObject();
        check(longSword.get("parent").getAsString().equals("minecraft:item/handheld"), "parent sword");
        c.item("iron_sword").modelLength = 1f;
        builder.build(c, game.packDir);
        JsonObject same = JsonParser.parseString(
                Files.readString(game.packDir.resolve("assets/minecraft/models/item/iron_sword.json"))).getAsJsonObject();
        var first = same.getAsJsonObject("display").getAsJsonObject("firstperson_righthand").getAsJsonArray("translation");
        check(Math.abs(first.get(0).getAsFloat() - 1.13f) < 0.001f && Math.abs(first.get(1).getAsFloat() - 3.2f) < 0.001f,
                "skala 1.0 sama dengan vanilla");

        c.general.texturesEnabled = false;
        check(builder.build(c, game.packDir).isEmpty(), "master off");
        check(!Files.exists(sword), "file lama dibersihkan");
    }

    private static void packSafety(Path temp) throws IOException {
        FakeGame game = new FakeGame(temp);
        Path textures = game.configs.texturesDir();
        PackBuilder builder = new PackBuilder(new TextureProcessor(FakeGame.VANILLA, textures), game.configs.soundsDir());
        ModConfig c = game.configs.config();
        String before = PackBuilder.signature(c, textures, game.configs.soundsDir());
        ModConfig.ItemSettings s = c.item("diamond_sword");
        s.handScale = 1.3f;
        check(PackBuilder.signature(c, textures, game.configs.soundsDir()).equals(before), "setting live tidak butuh apply");
        s.enabled = true;
        s.imports.put("diamond_sword", "mine.png");
        check(!PackBuilder.signature(c, textures, game.configs.soundsDir()).equals(before), "signature berubah");

        PackBuilder.Report missing = builder.build(c, game.packDir);
        check(missing.warnings().size() == 1, "peringatan file hilang");
        Pixels custom = new Pixels(32, 32);
        java.util.Arrays.fill(custom.argb, 0xFF00FF00);
        Files.write(textures.resolve("mine.png"), PngIO.write(custom));
        s.style = TextureStyle.GOLD;
        check(builder.build(c, game.packDir).textures() == 1, "import ditulis");
        Pixels written = PngIO.read(Files.newInputStream(
                game.packDir.resolve("assets/minecraft/textures/item/diamond_sword.png")));
        check(written.width == 32 && written.get(5, 5) == 0xFF00FF00, "import dipakai apa adanya");

        Files.write(temp.resolve("secret.png"), PngIO.write(custom));
        s.imports.put("diamond_sword", "../../secret.png");
        check(builder.build(c, game.packDir).warnings().size() == 1, "path traversal ditolak");

        ModConfig.ItemSettings shield = c.item("shield");
        shield.enabled = true;
        shield.imports.put("shield_base", "mine.png");
        PackBuilder.Report ratio = builder.build(c, game.packDir);
        check(ratio.warnings().stream().anyMatch(w -> w.contains("rasio")), "rasio entity divalidasi");

        c.sounds.killSound = KillSound.CUSTOM;
        c.sounds.customFile = "x.ogg";
        Files.writeString(game.configs.soundsDir().resolve("x.ogg"), "OggS-data");
        builder.build(c, game.packDir);
        check(Files.exists(game.packDir.resolve("assets/neonedge/sounds/custom/kill.ogg")), "suara custom disalin");
        Files.writeString(game.configs.soundsDir().resolve("x.ogg"), "RIFF-data");
        check(builder.build(c, game.packDir).warnings().stream().anyMatch(w -> w.contains("OGG")), "bukan OGG ditolak");

        Path foreign = temp.resolve("milikPengguna");
        Files.createDirectories(foreign.resolve("assets"));
        Files.writeString(foreign.resolve("assets/penting.txt"), "jangan dihapus");
        try {
            builder.build(c, foreign);
            check(false, "folder asing harus ditolak");
        } catch (IOException expected) {
            check(Files.exists(foreign.resolve("assets/penting.txt")), "file pengguna aman");
        }
    }

    private static void killDetection(Path temp) {
        KillDetector d = new KillDetector();
        UUID a = UUID.randomUUID();
        check(d.tick(1, List.of(obs(a, 0, false, false))).isEmpty(), "hidup");
        d.attacked(a, 2);
        check(d.tick(2, List.of(obs(a, 0, false, false))).isEmpty(), "belum mati");
        check(d.tick(3, List.of(obs(a, 0, true, false))).size() == 1, "kill dihitung");
        check(d.tick(4, List.of(obs(a, 0, true, true))).isEmpty(), "tidak dihitung dua kali");
        d.tick(5, List.of(obs(a, 0, false, false)));
        check(d.tick(6, List.of(obs(a, 0, true, false))).isEmpty(), "kematian tanpa hit setelah respawn");
        d.tick(7, List.of(obs(a, 0, false, true)));
        check(d.tick(8, List.of(obs(a, 0, true, false))).size() == 1, "dari damage source (crystal/panah)");

        UUID b = UUID.randomUUID();
        d.tick(10, List.of(obs(b, 0, false, false)));
        d.attacked(b, 10);
        check(d.tick(11 + KillDetector.HIT_WINDOW, List.of(obs(b, 0, true, false))).isEmpty(), "hit kedaluwarsa");

        UUID c = UUID.randomUUID();
        check(d.tick(300, List.of(obs(c, 0, true, true))).isEmpty(), "mayat yang baru dimuat diabaikan");

        UUID near = UUID.randomUUID();
        UUID far = UUID.randomUUID();
        d.tick(400, List.of(obs(near, 3, false, false), obs(far, 30, false, false)));
        d.area(0, 0, 0, 8, 401);
        d.tick(401, List.of(obs(near, 3, false, false), obs(far, 30, false, false)));
        List<KillDetector.Observation> kills = d.tick(402, List.of(obs(near, 3, true, false), obs(far, 30, true, false)));
        check(kills.size() == 1 && kills.get(0).id().equals(near), "anchor hanya yang dekat");
        d.tick(5000, List.of());
        d.clear();
    }

    private static KillDetector.Observation obs(UUID id, double x, boolean dead, boolean mine) {
        return new KillDetector.Observation(id, x, 0, 0, dead, mine);
    }

    private static void combo(Path temp) {
        ComboTracker t = new ComboTracker(5, 1);
        check(t.kill(100, 160) == 1 && t.kill(200, 160) == 2 && t.kill(360, 160) == 3, "berantai");
        check(t.kill(600, 160) == 1, "putus");
        check(t.bestCombo() == 3 && t.sessionKills() == 4 && t.totalKills() == 9, "statistik");
        t.died();
        check(t.streak() == 0 && t.kill(601, 160) == 1, "mati mereset");
        check(ComboTracker.comboName(2).equals("DOUBLE KILL") && ComboTracker.comboName(9).contains("9"), "nama");
    }

    private static void particles(Path temp) {
        ModConfig c = ModConfig.createDefault();
        for (KillEffectType type : KillEffectType.values()) {
            for (ShapeType shape : ShapeType.values()) {
                c.particles.customShape = shape;
                List<Particle> low = EffectShapes.create(type, c.effect(type), c.particles, 1, 2, 3, 1,
                        GraphicsPreset.LOW.density, new Random(1));
                List<Particle> high = EffectShapes.create(type, c.effect(type), c.particles, 1, 2, 3, 1,
                        GraphicsPreset.HIGH.density, new Random(1));
                check(!low.isEmpty() && low.size() < high.size(), type + " low " + low.size() + " < high " + high.size());
                for (Particle p : high) {
                    check(Double.isFinite(p.x() + p.y() + p.z() + p.vx() + p.vy() + p.vz()) && p.delay() >= 0
                            && p.delay() <= 4 * 20 + 40 && Math.abs(p.x() - 1) < 8 && p.y() > -2 && p.y() < 20,
                            type + " partikel wajar " + p);
                }
            }
        }
        ParticleScheduler s = new ParticleScheduler();
        List<Particle> many = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            many.add(new Particle(i % 2, dev.neonedge.core.effect.ParticleKind.DUST, 0, 0, 0, 0, 0, 0, 0, 1, null));
        }
        s.add(many);
        check(s.queued() == ParticleScheduler.MAX_QUEUED, "antrian dibatasi");
        check(s.tick(80).size() == 80 && s.tick(80).size() == 80 && s.tick(80).isEmpty() && s.queued() == 0, "anggaran");
    }

    private static void engine(Path temp) {
        ModConfig c = ModConfig.createDefault();
        KillEffectEngine e = new KillEffectEngine(() -> c, new ComboTracker(0, 0));
        check(e.onKill(0, 0, 0).size() == 1, "satu suara utama");
        check(e.scheduler().queued() > 0, "partikel dijadwalkan");
        int first = e.scheduler().queued();
        e.scheduler().clear();
        check(e.onKill(0, 0, 0).size() == 2 && e.scheduler().queued() > first && e.bannerCombo() == 2, "combo lebih besar");
        c.sounds.layerEffectSounds = true;
        check(e.onKill(0, 0, 0).size() <= 4, "suara berlapis dibatasi");
        e.scheduler().clear();
        c.general.killEffectsEnabled = false;
        check(e.onKill(0, 0, 0).isEmpty() && e.scheduler().queued() == 0 && e.combo().sessionKills() == 4,
                "efek mati, counter tetap");
        c.general.killEffectsEnabled = true;
        c.kill.effects.values().forEach(x -> x.enabled = false);
        c.kill.comboEnabled = false;
        c.sounds.enabled = false;
        check(e.onKill(0, 0, 0).isEmpty() && e.scheduler().queued() == 0, "semua efek off");
        check(e.preview(0, 0, 0, KillEffectType.BLOOD).isEmpty() && e.scheduler().queued() > 0, "test efek");
        check(e.combo().sessionKills() == 5, "test tidak menambah counter");
        for (int i = 0; i < 200; i++) e.tick();
        check(e.scheduler().queued() == 0 && e.bannerCombo() == 0, "selesai");
    }

    private static void useAnimation(Path temp) {
        for (UseAnimation a : UseAnimation.values()) {
            check(a.at(0, false).equals(UseAnimation.Transform.IDENTITY), a + " diam");
            check(a.at(1, true).equals(UseAnimation.Transform.IDENTITY), a + " selesai");
        }
        check(UseAnimation.SPIN.at(0.5f, false).rotY() == 180, "spin");
        check(UseAnimation.SPIN.at(0.5f, true).rotY() == -180, "spin kiri");
    }

    private static void frame(FakeGame game, ClientGui gui, int w, int h) {
        game.time += 50;
        AwtCanvas canvas = new AwtCanvas(w, h);
        gui.draw(canvas, w, h, -1, -1);
        check(canvas.openClips() == 0, "clip seimbang");
    }

    private static void guiPages(Path temp) {
        FakeGame game = new FakeGame(temp);
        ClientGui gui = new ClientGui(game);
        gui.opened();
        for (int[] size : new int[][]{{320, 240}, {427, 240}, {640, 360}, {960, 540}, {1920, 1080}}) {
            for (PageId page : PageId.values()) {
                gui.show(page);
                for (int i = 0; i < 3; i++) frame(game, gui, size[0], size[1]);
            }
        }
        for (CatalogItem item : ItemCatalog.all()) {
            gui.selection().textureItem = item.id();
            for (int t = 0; t < item.targets().size(); t++) {
                gui.selection().textureTarget = t;
                gui.show(PageId.TEXTURES);
                frame(game, gui, 640, 360);
            }
        }
        for (KillEffectType type : KillEffectType.values()) {
            gui.selection().effect = type;
            gui.show(PageId.KILL_EFFECTS);
            frame(game, gui, 427, 240);
        }
        for (String query : new String[]{"sword", "volume", "zzzz", "warna"}) {
            for (PageId page : PageId.values()) {
                gui.show(page);
                gui.setQuery(query);
                frame(game, gui, 640, 360);
            }
        }
    }

    private static void guiInteraction(Path temp) throws IOException {
        FakeGame game = new FakeGame(temp);
        ClientGui gui = new ClientGui(game);
        gui.opened();
        game.time += 1000;
        int w = 640, h = 360;
        frame(game, gui, w, h);
        // Panel 560x340 di tengah; sidebar mulai di y = panelY + 30, tinggi baris 22.
        int px = (w - 560) / 2, py = (h - 340) / 2;
        gui.mouseDown(px + 30, py + 30 + 3 * 22 + 5, 0);
        check(gui.page() == PageId.KILL_EFFECTS, "klik sidebar: " + gui.page());
        game.time += 1000;
        frame(game, gui, w, h);
        boolean enabled = game.configs.config().general.killEffectsEnabled;
        gui.mouseDown(px + 130, py + 31 + 6, 0);
        check(game.configs.config().general.killEffectsEnabled != enabled, "klik toggle");
        gui.mouseDown(px + 200, py + 12, 0);
        for (char ch : "elytra".toCharArray()) gui.charTyped(ch);
        check(gui.query().equals("elytra") && gui.isTyping(), "ketik di search");
        gui.keyDown(ClientGui.KEY_BACKSPACE);
        check(gui.query().equals("elytr"), "backspace");
        gui.keyDown(ClientGui.KEY_ESCAPE);
        check(!gui.isTyping() && !game.closed, "esc melepas fokus");
        gui.keyDown(ClientGui.KEY_ESCAPE);
        check(game.closed, "esc menutup");

        gui.setQuery("");
        gui.show(PageId.TEXTURES);
        check(!gui.pendingApply(), "awalnya tidak ada perubahan");
        Pixels custom = new Pixels(16, 16);
        java.util.Arrays.fill(custom.argb, 0xFFFF0000);
        Path file = temp.resolve("merah saya.png");
        Files.write(file, PngIO.write(custom));
        gui.filesDropped(List.of(file));
        check("merah_saya.png".equals(game.configs.config().item("diamond_sword").imports.get("diamond_sword")),
                "drag and drop memasang texture");
        game.time += 1000;
        check(gui.pendingApply(), "perlu apply");
        gui.apply();
        check(!gui.pendingApply(), "sudah diterapkan");
        check(Files.exists(game.packDir.resolve("assets/minecraft/textures/item/diamond_sword.png")), "pack ditulis");
        gui.closed();
        check(Files.readString(game.configs.profilesDir().resolve("default.json")).contains("merah_saya.png"), "auto-save");
        check(!gui.confirm("a") && gui.confirm("a"), "konfirmasi dua klik");
    }

    private static void guiFuzz(Path temp) {
        FakeGame game = new FakeGame(temp);
        ClientGui gui = new ClientGui(game);
        gui.opened();
        Random random = new Random(42);
        int w = 640, h = 360;
        NullCanvas canvas = new NullCanvas();
        for (int i = 0; i < 40_000; i++) {
            if (i % 4 == 0) {
                if (i % 2000 == 0) {
                    w = 320 + random.nextInt(700);
                    h = 240 + random.nextInt(300);
                }
                game.time += random.nextInt(120);
                gui.draw(canvas, w, h, random.nextInt(w), random.nextInt(h));
                game.engine.tick();
            }
            double x = random.nextInt(w), y = random.nextInt(h);
            switch (random.nextInt(12)) {
                case 0, 1, 2, 3, 4 -> gui.mouseDown(x, y, 0);
                case 5 -> gui.mouseDrag(x, y);
                case 6 -> gui.mouseUp();
                case 7 -> gui.scroll(x, y, random.nextBoolean() ? 1 : -3);
                case 8 -> gui.charTyped(32 + random.nextInt(95));
                case 9 -> gui.keyDown(random.nextBoolean() ? ClientGui.KEY_BACKSPACE : ClientGui.KEY_ENTER);
                case 10 -> gui.show(PageId.values()[random.nextInt(PageId.values().length)]);
                default -> {
                    if (random.nextInt(50) == 0) game.engine.onKill(0, 0, 0);
                }
            }
        }
        gui.closed();
        check(canvas.openClips == 0, "clip seimbang setelah input acak");
    }

    /** Menyimpan gambar tiap halaman untuk pemeriksaan visual. */
    private static void render(Path folder) throws IOException {
        Path temp = Files.createTempDirectory("neonedge-render");
        FakeGame game = new FakeGame(temp);
        ModConfig c = game.configs.config();
        c.general.rgbAccent = false;
        c.item("diamond_sword").enabled = true;
        c.item("diamond_sword").style = TextureStyle.NEON;
        c.item("netherite_sword").enabled = true;
        c.item("netherite_sword").style = TextureStyle.FUTURISTIC;
        c.item("netherite_sword").tintColor = 0x2BF0FF;
        c.item("netherite_sword").model = ModelVariant.LONG_BLADE;
        ClientGui gui = new ClientGui(game);
        gui.opened();
        Files.createDirectories(folder);
        for (int[] size : new int[][]{{640, 360}, {427, 240}}) {
            for (PageId page : PageId.values()) {
                gui.show(page);
                game.time += 2000;
                AwtCanvas canvas = new AwtCanvas(size[0], size[1]);
                gui.draw(canvas, size[0], size[1], -1, -1);
                game.time += 2000;
                canvas = new AwtCanvas(size[0], size[1]);
                gui.draw(canvas, size[0], size[1], -1, -1);
                ImageIO.write(canvas.image, "png",
                        folder.resolve(size[0] + "-" + page.ordinal() + "-" + page.name().toLowerCase() + ".png").toFile());
            }
        }
        game.engine.onKill(0, 0, 0);
        game.engine.onKill(0, 0, 0);
        AwtCanvas hud = new AwtCanvas(427, 240);
        Hud.draw(hud, 427, 240, c, game.engine, 0);
        ImageIO.write(hud.image, "png", folder.resolve("hud.png").toFile());
        delete(temp);
        System.out.println("Render disimpan di " + folder);
    }
}
