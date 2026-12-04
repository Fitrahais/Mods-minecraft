package dev.neonedge.core.effect;

import dev.neonedge.core.config.ModConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** Menggabungkan combo, partikel, dan suara untuk satu kill. */
public final class KillEffectEngine {
    private static final int MAX_LAYERED_SOUNDS = 3;

    private final Supplier<ModConfig> config;
    private final ParticleScheduler scheduler = new ParticleScheduler();
    private final ComboTracker combo;
    private final Random random = new Random();
    private long tick;
    private long bannerUntil = Long.MIN_VALUE;
    private int bannerCombo;

    public KillEffectEngine(Supplier<ModConfig> config, ComboTracker combo) {
        this.config = config;
        this.combo = combo;
    }

    public ComboTracker combo() { return combo; }
    public ParticleScheduler scheduler() { return scheduler; }
    public long now() { return tick; }

    /** Kill asli: menambah counter dan memainkan efek. */
    public List<SoundRequest> onKill(double x, double y, double z) {
        ModConfig c = config.get();
        int window = Math.round(c.kill.comboWindowSeconds * 20);
        int count = combo.kill(tick, window);
        bannerCombo = count;
        bannerUntil = tick + 50;
        if (!c.general.killEffectsEnabled) return List.of();
        return play(x, y, z, c.kill.comboEnabled ? count : 1);
    }

    /** Memainkan efek tanpa menambah counter (tombol Test). */
    public List<SoundRequest> preview(double x, double y, double z, KillEffectType only) {
        ModConfig c = config.get();
        if (only == null) return play(x, y, z, 1);
        emit(only, c.effect(only), x, y, z, 1f);
        List<SoundRequest> sounds = new ArrayList<>();
        addSound(sounds, c.sounds.layerEffectSounds ? only.signatureSound : c.sounds.killSound, 1f);
        return sounds;
    }

    private List<SoundRequest> play(double x, double y, double z, int comboCount) {
        ModConfig c = config.get();
        float boost = Math.min(2.2f, 1f + 0.25f * (comboCount - 1));
        List<SoundRequest> sounds = new ArrayList<>();
        List<KillSound> layered = new ArrayList<>();
        for (KillEffectType type : KillEffectType.values()) {
            ModConfig.EffectSettings e = c.effect(type);
            if (!e.enabled) continue;
            emit(type, e, x, y, z, boost);
            KillSound s = type.signatureSound;
            if (s != KillSound.NONE && !layered.contains(s)) layered.add(s);
        }
        addSound(sounds, c.sounds.killSound, 1f);
        if (c.sounds.layerEffectSounds) {
            for (KillSound s : layered) {
                if (sounds.size() >= MAX_LAYERED_SOUNDS) break;
                if (s != c.sounds.killSound) addSound(sounds, s, 1f);
            }
        }
        if (comboCount > 1) {
            // Cincin tambahan menandai combo.
            ModConfig.EffectSettings ring = new ModConfig.EffectSettings(true, c.effect(KillEffectType.NEON_RING).color);
            ring.duration = 0.8f;
            emit(KillEffectType.NEON_RING, ring, x, y + 0.3, z, Math.min(2f, 0.4f + 0.2f * comboCount));
            if (c.sounds.comboSound) {
                addSound(sounds, KillSound.CHIME, Math.min(2f, 1f + 0.12f * (comboCount - 1)));
            }
        }
        return sounds;
    }

    private void emit(KillEffectType type, ModConfig.EffectSettings e, double x, double y, double z, float boost) {
        ModConfig c = config.get();
        scheduler.add(EffectShapes.create(type, e, c.particles, x, y, z,
                e.intensity * boost, c.effectiveDensity(), random));
    }

    private void addSound(List<SoundRequest> out, KillSound sound, float pitchFactor) {
        ModConfig.Sounds s = config.get().sounds;
        if (!s.enabled || s.volume <= 0f || sound == KillSound.NONE) return;
        String id = sound == KillSound.VANILLA ? s.vanillaSound : sound.id;
        float pitch = Math.max(0.5f, Math.min(2f, s.pitch * pitchFactor));
        out.add(new SoundRequest(id, s.volume, pitch));
    }

    public SoundRequest soundPreview(KillSound sound) {
        List<SoundRequest> out = new ArrayList<>();
        addSound(out, sound, 1f);
        return out.isEmpty() ? null : out.get(0);
    }

    /** Dipanggil sekali per tick; mengembalikan partikel yang harus dimunculkan. */
    public List<Particle> tick() {
        tick++;
        return scheduler.tick(config.get().effectiveBudget());
    }

    /** Combo yang sedang ditampilkan di HUD, atau 0. */
    public int bannerCombo() {
        return tick < bannerUntil ? bannerCombo : 0;
    }

    public float bannerRemaining() {
        return Math.max(0f, Math.min(1f, (bannerUntil - tick) / 12f));
    }

    public void disconnect() {
        scheduler.clear();
        combo.disconnect();
        bannerUntil = Long.MIN_VALUE;
    }
}
