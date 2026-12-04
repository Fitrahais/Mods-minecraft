package dev.neonedge.core.gui;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.ComboTracker;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.texture.Colors;

/** Kill counter dan banner combo di layar permainan. */
public final class Hud {
    private Hud() {
    }

    public static void draw(Canvas canvas, int width, int height, ModConfig config,
                            KillEffectEngine engine, long millis) {
        if (!config.hud.enabled) return;
        int accent = accent(config, millis);
        ComboTracker combo = engine.combo();

        if (config.hud.showCounter) {
            String main = "KILLS " + combo.sessionKills();
            String sub = "Streak " + combo.streak() + "  Best x" + combo.bestCombo();
            int w = Math.max(canvas.textWidth(main), canvas.textWidth(sub)) + 12;
            int h = 26;
            ModConfig.HudCorner corner = config.hud.corner;
            int x = corner == ModConfig.HudCorner.TOP_LEFT || corner == ModConfig.HudCorner.BOTTOM_LEFT
                    ? 4 : width - w - 4;
            int y = corner == ModConfig.HudCorner.TOP_LEFT || corner == ModConfig.HudCorner.TOP_RIGHT
                    ? 4 : height - h - 4;
            canvas.fill(x, y, x + w, y + h, 0x90080A12);
            canvas.fill(x, y, x + 2, y + h, Colors.alpha(accent, 1f));
            canvas.text(main, x + 7, y + 4, 0xFFFFFFFF);
            canvas.text(sub, x + 7, y + 15, 0xFFA8AEC8);
        }

        int shown = engine.bannerCombo();
        if (config.hud.showCombo && shown >= 2) {
            float fade = engine.bannerRemaining();
            if (fade > 0.05f) {
                String text = ComboTracker.comboName(shown);
                int tw = canvas.textWidth(text);
                int x = (width - tw) / 2;
                int y = height / 4;
                int line = Math.round((tw / 2f + 16) * fade);
                canvas.fill(width / 2 - line, y + 12, width / 2 + line, y + 13, Colors.alpha(accent, fade));
                canvas.text(text, x, y, Colors.alpha(Colors.mix(accent, 0xFFFFFF, 0.5f), fade));
            }
        }
    }

    public static int accent(ModConfig config, long millis) {
        if (!config.general.rgbAccent) return config.general.accentColor;
        float phase = (millis % 1_000_000L) / 1000f * config.general.rgbSpeed * 0.2f;
        return Colors.hsv(phase, 0.65f, 1f);
    }
}
