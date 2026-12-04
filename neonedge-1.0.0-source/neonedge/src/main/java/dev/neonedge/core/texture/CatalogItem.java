package dev.neonedge.core.texture;

import java.util.List;

/**
 * Satu entri di Texture Manager.
 *
 * @param id       kunci config
 * @param name     nama tampilan
 * @param category kategori
 * @param itemIds  id item Minecraft (tanpa namespace) yang termasuk entri ini
 * @param targets  texture yang bisa diganti
 */
public record CatalogItem(String id, String name, Category category, List<String> itemIds, List<TextureTarget> targets) {
    public enum Category {
        CRYSTAL("Crystal & Anchor"),
        SWORD("Sword"),
        SPEAR("Spear & Trident"),
        AXE("Axe"),
        PICKAXE("Pickaxe"),
        ARMOR("Armor & Elytra"),
        DEFENSE("Totem & Shield"),
        PVP("Item PvP lain");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public boolean isWeapon() {
        return category == Category.SWORD || category == Category.SPEAR || category == Category.AXE
                || id.equals("mace") || id.equals("end_crystal") || id.equals("respawn_anchor");
    }

    public List<ModelVariant> modelVariants() {
        if (category == Category.SWORD) {
            return List.of(ModelVariant.DEFAULT, ModelVariant.SHORT_BLADE, ModelVariant.LONG_BLADE, ModelVariant.CUSTOM_LENGTH);
        }
        if (id.equals("end_crystal")) return List.of(ModelVariant.DEFAULT, ModelVariant.CRYSTAL_3D);
        return List.of(ModelVariant.DEFAULT);
    }
}
