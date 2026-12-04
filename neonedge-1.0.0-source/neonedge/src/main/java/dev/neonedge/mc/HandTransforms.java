package dev.neonedge.mc;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.texture.CatalogItem;
import dev.neonedge.core.texture.ItemCatalog;
import dev.neonedge.core.texture.UseAnimation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Ukuran, posisi, dan animasi item first-person (dipanggil dari mixin). */
public final class HandTransforms {
    public static final int FULL_BRIGHT = 0xF000F0;

    private HandTransforms() {
    }

    /** Pengaturan aktif untuk item ini, atau null bila item memakai tampilan vanilla. */
    public static ModConfig.ItemSettings settingsFor(ItemStack stack) {
        ConfigManager configs = NeonEdgeClient.configs();
        if (configs == null || stack.isEmpty() || !configs.config().general.texturesEnabled) return null;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!id.getNamespace().equals("minecraft")) return null;
        CatalogItem item = ItemCatalog.byItemId(id.getPath());
        if (item == null) return null;
        ModConfig.ItemSettings settings = configs.config().items.get(item.id());
        return settings != null && settings.enabled ? settings : null;
    }

    public static void apply(MatrixStack matrices, ModConfig.ItemSettings settings, float swing, boolean leftHand) {
        UseAnimation.Transform t = settings.useAnimation.at(swing, leftHand);
        matrices.translate(t.x(), t.y() + settings.handHeight, t.z());
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(t.rotX()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t.rotY()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(t.rotZ()));
        float scale = settings.handScale * t.scale();
        matrices.scale(scale, scale, scale);
    }
}
