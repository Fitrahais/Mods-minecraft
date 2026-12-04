package dev.neonedge.core.texture;

import java.util.List;

/**
 * Satu file texture vanilla yang bisa diganti.
 *
 * @param key        kunci stabil yang dipakai di config
 * @param label      nama untuk GUI
 * @param paths      kandidat path relatif terhadap assets/minecraft; yang pertama ada di vanilla dipakai
 * @param animatable true untuk sprite item/block (mendukung .mcmeta)
 */
public record TextureTarget(String key, String label, List<String> paths, boolean animatable) {
}
