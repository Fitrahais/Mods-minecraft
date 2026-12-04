package dev.neonedge.core.gui;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.effect.KillEffectType;
import dev.neonedge.core.effect.SoundRequest;
import dev.neonedge.core.texture.VanillaSource;

import java.nio.file.Path;

/** Semua hal yang diminta GUI kepada game. */
public interface GuiHost {
    ConfigManager configs();

    KillEffectEngine engine();

    long millis();

    /** Asset vanilla untuk preview dan template. */
    VanillaSource vanilla();

    /** Membuat resource pack dan me-reload resource. Mengembalikan pesan status. */
    String applyPack();

    /** Memainkan efek di depan pemain. False bila tidak sedang di dunia. */
    boolean testEffect(KillEffectType type);

    void playSound(SoundRequest request);

    void openFolder(Path folder);

    void close();
}
