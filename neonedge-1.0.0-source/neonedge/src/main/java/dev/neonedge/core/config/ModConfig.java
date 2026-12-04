package dev.neonedge.core.config;

import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.KillSound;
import dev.neonedge.core.effect.ShapeType;
import dev.neonedge.core.texture.ModelVariant;
import dev.neonedge.core.texture.TextureAnim;
import dev.neonedge.core.texture.TextureStyle;
import dev.neonedge.core.texture.UseAnimation;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Seluruh pengaturan satu profil. Disimpan sebagai JSON.
 * Field yang hilang di file lama otomatis memakai nilai default; {@link #sanitize()}
 * memperbaiki nilai yang rusak atau di luar batas.
 */
public final class ModConfig {
    public static final int CURRENT_VERSION = 1;

    public int version = CURRENT_VERSION;
    public General general = new General();
    public Map<String, ItemSettings> items = new LinkedHashMap<>();
    public Kill kill = new Kill();
    public Particles particles = new Particles();
    public Sounds sounds = new Sounds();
    public Hud hud = new Hud();

    public static final class General {
        public boolean texturesEnabled = true;
        public boolean killEffectsEnabled = true;
        public boolean autoSave = true;
        public boolean animations = true;
        public boolean rgbAccent = true;
        public float rgbSpeed = 0.5f;
        public int accentColor = 0x7C5CFF;
    }

    /** Pengaturan tampilan untuk satu entri katalog (mis. "diamond_sword"). */
    public static final class ItemSettings {
        public boolean enabled = false;
        public TextureStyle style = TextureStyle.VANILLA;
        /** Path target texture -> nama file PNG di folder import. */
        public Map<String, String> imports = new LinkedHashMap<>();
        public int tintColor = 0xFF3DF2;
        public float tintStrength = 0f;
        public TextureAnim animation = TextureAnim.NONE;
        public float animationSpeed = 1f;
        public ModelVariant model = ModelVariant.DEFAULT;
        public float modelLength = 1f;
        public float handScale = 1f;
        public float handHeight = 0f;
        public UseAnimation useAnimation = UseAnimation.NONE;
        public boolean glow = false;
    }

    public static final class EffectSettings {
        public boolean enabled;
        public int color;
        public float intensity = 1f;
        public float duration = 1.2f;

        public EffectSettings() {
            this(false, 0xFFFFFF);
        }

        public EffectSettings(boolean enabled, int color) {
            this.enabled = enabled;
            this.color = color;
        }
    }

    public static final class Kill {
        public boolean countMobs = false;
        public boolean comboEnabled = true;
        public float comboWindowSeconds = 8f;
        public Map<KillEffectType, EffectSettings> effects = new LinkedHashMap<>();
    }

    public static final class Particles {
        public GraphicsPreset preset = GraphicsPreset.MEDIUM;
        public float density = 1f;
        public int budgetPerTick = 200;
        public int maxDistance = 48;
        public float dustSize = 1f;
        public boolean tridentTrail = true;
        public String customParticle = "minecraft:end_rod";
        public ShapeType customShape = ShapeType.SPHERE;
        public int customCount = 80;
    }

    public static final class Sounds {
        public boolean enabled = true;
        public float volume = 0.8f;
        public float pitch = 1f;
        public KillSound killSound = KillSound.ZAP;
        public String vanillaSound = "minecraft:entity.player.levelup";
        public boolean layerEffectSounds = false;
        public boolean comboSound = true;
        /** Nama file .ogg di folder sounds untuk pilihan CUSTOM. */
        public String customFile = "";
    }

    public static final class Hud {
        public boolean enabled = true;
        public boolean showCounter = true;
        public boolean showCombo = true;
        public HudCorner corner = HudCorner.TOP_LEFT;
    }

    public enum HudCorner {
        TOP_LEFT("Kiri atas"), TOP_RIGHT("Kanan atas"), BOTTOM_LEFT("Kiri bawah"), BOTTOM_RIGHT("Kanan bawah");

        public final String label;

        HudCorner(String label) {
            this.label = label;
        }
    }

    public static ModConfig createDefault() {
        ModConfig config = new ModConfig();
        config.sanitize();
        return config;
    }

    public ItemSettings item(String id) {
        return items.computeIfAbsent(id, key -> new ItemSettings());
    }

    public EffectSettings effect(KillEffectType type) {
        return kill.effects.computeIfAbsent(type, KillEffectType::defaults);
    }

    public float effectiveDensity() {
        return particles.preset == GraphicsPreset.CUSTOM ? particles.density : particles.preset.density;
    }

    public int effectiveBudget() {
        return particles.preset == GraphicsPreset.CUSTOM ? particles.budgetPerTick : particles.preset.budgetPerTick;
    }

    public int effectiveDistance() {
        return particles.preset == GraphicsPreset.CUSTOM ? particles.maxDistance : particles.preset.maxDistance;
    }

    public void sanitize() {
        version = CURRENT_VERSION;
        if (general == null) general = new General();
        if (items == null) items = new LinkedHashMap<>();
        if (kill == null) kill = new Kill();
        if (particles == null) particles = new Particles();
        if (sounds == null) sounds = new Sounds();
        if (hud == null) hud = new Hud();

        general.rgbSpeed = clamp(general.rgbSpeed, 0.05f, 2f);
        general.accentColor &= 0xFFFFFF;

        items.values().removeIf(v -> v == null);
        for (ItemSettings s : items.values()) {
            if (s.style == null) s.style = TextureStyle.VANILLA;
            if (s.imports == null) s.imports = new LinkedHashMap<>();
            s.imports.values().removeIf(v -> v == null || v.isBlank());
            if (s.animation == null) s.animation = TextureAnim.NONE;
            if (s.model == null) s.model = ModelVariant.DEFAULT;
            if (s.useAnimation == null) s.useAnimation = UseAnimation.NONE;
            s.tintColor &= 0xFFFFFF;
            s.tintStrength = clamp(s.tintStrength, 0f, 1f);
            s.animationSpeed = clamp(s.animationSpeed, 0.25f, 4f);
            s.modelLength = clamp(s.modelLength, 0.5f, 1.8f);
            s.handScale = clamp(s.handScale, 0.4f, 1.6f);
            s.handHeight = clamp(s.handHeight, -0.5f, 0.3f);
        }

        if (kill.effects == null) kill.effects = new LinkedHashMap<>();
        kill.effects.remove(null);
        kill.effects.values().removeIf(v -> v == null);
        for (KillEffectType type : KillEffectType.values()) {
            EffectSettings e = effect(type);
            e.color &= 0xFFFFFF;
            e.intensity = clamp(e.intensity, 0.25f, 2f);
            e.duration = clamp(e.duration, 0.25f, 4f);
        }
        kill.comboWindowSeconds = clamp(kill.comboWindowSeconds, 2f, 30f);

        if (particles.preset == null) particles.preset = GraphicsPreset.MEDIUM;
        if (particles.customShape == null) particles.customShape = ShapeType.SPHERE;
        if (particles.customParticle == null) particles.customParticle = "minecraft:end_rod";
        particles.density = clamp(particles.density, 0.1f, 2f);
        particles.budgetPerTick = (int) clamp(particles.budgetPerTick, 20, 1000);
        particles.maxDistance = (int) clamp(particles.maxDistance, 8, 128);
        particles.dustSize = clamp(particles.dustSize, 0.4f, 2.5f);
        particles.customCount = (int) clamp(particles.customCount, 5, 300);

        if (sounds.killSound == null) sounds.killSound = KillSound.ZAP;
        if (sounds.vanillaSound == null) sounds.vanillaSound = "minecraft:entity.player.levelup";
        if (sounds.customFile == null) sounds.customFile = "";
        sounds.volume = clamp(sounds.volume, 0f, 1f);
        sounds.pitch = clamp(sounds.pitch, 0.5f, 2f);

        if (hud.corner == null) hud.corner = HudCorner.TOP_LEFT;
    }

    public static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
