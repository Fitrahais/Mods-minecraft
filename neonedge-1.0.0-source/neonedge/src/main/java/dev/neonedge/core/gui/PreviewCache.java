package dev.neonedge.core.gui;

import com.google.gson.Gson;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.texture.Pixels;
import dev.neonedge.core.texture.TextureProcessor;
import dev.neonedge.core.texture.TextureTarget;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Cache hasil preview agar gambar tidak diproses ulang setiap frame. */
public final class PreviewCache {
    private static final int CAPACITY = 24;
    private static final Gson GSON = new Gson();

    public record Preview(Pixels before, Pixels after, int frames, String note) {
        public Pixels beforeFrame(long millis) {
            if (before == null) return null;
            int count = before.height > before.width && before.height % before.width == 0 ? before.height / before.width : 1;
            return count == 1 ? before : before.frame((int) (millis / 100 % count), before.width);
        }

        public Pixels afterFrame(long millis) {
            if (after == null) return null;
            if (frames <= 1) return after;
            return after.frame((int) (millis / 100 % frames), after.height / frames);
        }
    }

    private final GuiHost host;
    private final Map<String, Preview> cache = new LinkedHashMap<>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Preview> eldest) {
            return size() > CAPACITY;
        }
    };

    PreviewCache(GuiHost host) {
        this.host = host;
    }

    public Preview get(String itemId, TextureTarget target, ModConfig.ItemSettings settings) {
        String key = itemId + "/" + target.key() + "/" + GSON.toJson(settings);
        return cache.computeIfAbsent(key, k -> create(target, settings));
    }

    private Preview create(TextureTarget target, ModConfig.ItemSettings settings) {
        TextureProcessor processor = new TextureProcessor(host.vanilla(), host.configs().texturesDir());
        try {
            TextureProcessor.Result result = processor.process(target, settings);
            if (result == null) return new Preview(null, null, 1, "Texture tidak ada di versi ini");
            Pixels before = processor.loadVanilla(result.path());
            String note = result.warnings().isEmpty() ? "" : result.warnings().get(0);
            return new Preview(before, result.image(), result.frames(), note);
        } catch (IOException | IllegalArgumentException e) {
            return new Preview(null, null, 1, "Gagal memuat: " + e.getMessage());
        }
    }

    public void clear() {
        cache.clear();
    }
}
