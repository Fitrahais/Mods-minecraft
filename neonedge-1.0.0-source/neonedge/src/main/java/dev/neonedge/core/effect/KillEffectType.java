package dev.neonedge.core.effect;

import dev.neonedge.core.config.ModConfig;

public enum KillEffectType {
    LIGHTNING("Lightning", 0x7DF9FF, true, KillSound.ZAP),
    EXPLOSION("Explosion", 0xFF8A2A, false, KillSound.BOOM),
    CRYSTAL_SHATTER("Crystal Shatter", 0xE85CFF, false, KillSound.SHATTER),
    SOUL("Soul", 0x35E0D0, false, KillSound.SOUL),
    FLAME("Flame", 0xFF5A1F, false, KillSound.BOOM),
    BLOOD("Blood (opsional)", 0xA00010, false, KillSound.NONE),
    ELECTRIC("Electric", 0x4DA6FF, false, KillSound.ZAP),
    SMOKE("Smoke", 0x777788, false, KillSound.NONE),
    NEON_RING("Neon Ring", 0xFF2BD6, true, KillSound.CHIME),
    CUSTOM("Custom Particle", 0xFFFFFF, false, KillSound.CHIME);

    public final String label;
    public final int defaultColor;
    public final boolean defaultEnabled;
    public final KillSound signatureSound;

    KillEffectType(String label, int defaultColor, boolean defaultEnabled, KillSound signatureSound) {
        this.label = label;
        this.defaultColor = defaultColor;
        this.defaultEnabled = defaultEnabled;
        this.signatureSound = signatureSound;
    }

    public ModConfig.EffectSettings defaults() {
        return new ModConfig.EffectSettings(defaultEnabled, defaultColor);
    }
}
