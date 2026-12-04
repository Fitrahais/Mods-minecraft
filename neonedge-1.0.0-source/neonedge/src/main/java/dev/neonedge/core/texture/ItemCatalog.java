package dev.neonedge.core.texture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Daftar semua item yang bisa di-custom. Tambahkan item baru di sini. */
public final class ItemCatalog {
    private static final Map<String, CatalogItem> ITEMS = new LinkedHashMap<>();
    private static final Map<String, CatalogItem> BY_ITEM_ID = new LinkedHashMap<>();

    private ItemCatalog() {
    }

    static {
        add("end_crystal", "End Crystal", CatalogItem.Category.CRYSTAL, List.of("end_crystal"), List.of(
                item("end_crystal", "Icon item"),
                entity("crystal_entity", "Crystal di dunia", "textures/entity/end_crystal/end_crystal.png")));
        add("respawn_anchor", "Respawn Anchor", CatalogItem.Category.CRYSTAL, List.of("respawn_anchor"), List.of(
                block("respawn_anchor_top", "Atas (terisi)"),
                block("respawn_anchor_top_off", "Atas (kosong)"),
                block("respawn_anchor_bottom", "Bawah"),
                block("respawn_anchor_side0", "Sisi, charge 0"),
                block("respawn_anchor_side1", "Sisi, charge 1"),
                block("respawn_anchor_side2", "Sisi, charge 2"),
                block("respawn_anchor_side3", "Sisi, charge 3"),
                block("respawn_anchor_side4", "Sisi, charge 4")));

        String[] tiers = {"wooden", "stone", "copper", "iron", "golden", "diamond", "netherite"};
        for (String tier : tiers) {
            simple(tier + "_sword", title(tier) + " Sword", CatalogItem.Category.SWORD);
        }
        for (String tier : tiers) {
            String id = tier + "_spear";
            add(id, title(tier) + " Spear", CatalogItem.Category.SPEAR, List.of(id), List.of(
                    item(id, "Icon inventory"),
                    item(id + "_in_hand", "Di tangan")));
        }
        add("trident", "Trident", CatalogItem.Category.SPEAR, List.of("trident"), List.of(
                item("trident", "Icon inventory"),
                new TextureTarget("trident_entity", "Di tangan & dilempar",
                        List.of("textures/entity/trident.png", "textures/entity/trident/trident.png"), false)));
        for (String tier : tiers) {
            simple(tier + "_axe", title(tier) + " Axe", CatalogItem.Category.AXE);
        }
        simple("mace", "Mace", CatalogItem.Category.AXE);
        for (String tier : tiers) {
            simple(tier + "_pickaxe", title(tier) + " Pickaxe", CatalogItem.Category.PICKAXE);
        }

        for (String material : new String[]{"chainmail", "copper", "iron", "golden", "diamond", "netherite"}) {
            String asset = material.equals("golden") ? "gold" : material;
            List<String> ids = new ArrayList<>();
            List<TextureTarget> targets = new ArrayList<>();
            for (String piece : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                ids.add(material + "_" + piece);
                targets.add(item(material + "_" + piece, "Icon " + piece));
            }
            targets.add(entity(material + "_layer1", "Dipakai: badan",
                    "textures/entity/equipment/humanoid/" + asset + ".png"));
            targets.add(entity(material + "_layer2", "Dipakai: kaki",
                    "textures/entity/equipment/humanoid_leggings/" + asset + ".png"));
            add(material + "_armor", title(material) + " Armor", CatalogItem.Category.ARMOR, ids, targets);
        }
        add("elytra", "Elytra", CatalogItem.Category.ARMOR, List.of("elytra"), List.of(
                item("elytra", "Icon item"),
                new TextureTarget("elytra_broken", "Icon rusak",
                        List.of("textures/item/elytra_broken.png", "textures/item/broken_elytra.png"), true),
                entity("elytra_wings", "Sayap dipakai", "textures/entity/equipment/wings/elytra.png")));

        simple("totem_of_undying", "Totem of Undying", CatalogItem.Category.DEFENSE);
        add("shield", "Shield", CatalogItem.Category.DEFENSE, List.of("shield"), List.of(
                entity("shield_base", "Shield berpola", "textures/entity/shield_base.png"),
                entity("shield_base_nopattern", "Shield polos", "textures/entity/shield_base_nopattern.png")));

        add("golden_apple", "Golden Apple", CatalogItem.Category.PVP,
                List.of("golden_apple", "enchanted_golden_apple"), List.of(item("golden_apple", "Icon item")));
        simple("golden_carrot", "Golden Carrot", CatalogItem.Category.PVP);
        simple("ender_pearl", "Ender Pearl", CatalogItem.Category.PVP);
        simple("wind_charge", "Wind Charge", CatalogItem.Category.PVP);
        add("bow", "Bow", CatalogItem.Category.PVP, List.of("bow"), List.of(
                item("bow", "Diam"), item("bow_pulling_0", "Tarik 1"),
                item("bow_pulling_1", "Tarik 2"), item("bow_pulling_2", "Tarik 3")));
        add("crossbow", "Crossbow", CatalogItem.Category.PVP, List.of("crossbow"), List.of(
                item("crossbow_standby", "Diam"), item("crossbow_pulling_0", "Tarik 1"),
                item("crossbow_pulling_1", "Tarik 2"), item("crossbow_pulling_2", "Tarik 3"),
                item("crossbow_arrow", "Terisi panah"), item("crossbow_firework", "Terisi roket")));
        simple("arrow", "Arrow", CatalogItem.Category.PVP);
        simple("experience_bottle", "XP Bottle", CatalogItem.Category.PVP);
        simple("firework_rocket", "Firework Rocket", CatalogItem.Category.PVP);
        simple("chorus_fruit", "Chorus Fruit", CatalogItem.Category.PVP);
        simple("water_bucket", "Water Bucket", CatalogItem.Category.PVP);
        simple("lava_bucket", "Lava Bucket", CatalogItem.Category.PVP);
        simple("flint_and_steel", "Flint and Steel", CatalogItem.Category.PVP);
        add("potion", "Potion", CatalogItem.Category.PVP, List.of("potion", "splash_potion", "lingering_potion"), List.of(
                item("potion", "Botol"), item("splash_potion", "Splash"),
                item("lingering_potion", "Lingering"), item("potion_overlay", "Isi cairan")));
        for (String name : new String[]{"obsidian", "glowstone", "cobweb"}) {
            add(name, title(name), CatalogItem.Category.PVP, List.of(name), List.of(block(name, "Block")));
        }
    }

    public static List<CatalogItem> all() {
        return List.copyOf(ITEMS.values());
    }

    public static CatalogItem get(String id) {
        return ITEMS.get(id);
    }

    /** Cari entri berdasarkan id item Minecraft (path saja), null bila tidak terdaftar. */
    public static CatalogItem byItemId(String itemId) {
        return BY_ITEM_ID.get(itemId);
    }

    public static List<CatalogItem> inCategory(CatalogItem.Category category) {
        List<CatalogItem> out = new ArrayList<>();
        for (CatalogItem item : ITEMS.values()) {
            if (item.category() == category) out.add(item);
        }
        return Collections.unmodifiableList(out);
    }

    private static void simple(String id, String name, CatalogItem.Category category) {
        add(id, name, category, List.of(id), List.of(item(id, "Icon item")));
    }

    private static void add(String id, String name, CatalogItem.Category category,
                            List<String> itemIds, List<TextureTarget> targets) {
        CatalogItem entry = new CatalogItem(id, name, category, List.copyOf(itemIds), List.copyOf(targets));
        ITEMS.put(id, entry);
        for (String itemId : itemIds) BY_ITEM_ID.put(itemId, entry);
    }

    private static TextureTarget item(String name, String label) {
        return new TextureTarget(name, label, List.of("textures/item/" + name + ".png"), true);
    }

    private static TextureTarget block(String name, String label) {
        return new TextureTarget("block_" + name, label, List.of("textures/block/" + name + ".png"), true);
    }

    private static TextureTarget entity(String key, String label, String path) {
        return new TextureTarget(key, label, List.of(path), false);
    }

    private static String title(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }
}
