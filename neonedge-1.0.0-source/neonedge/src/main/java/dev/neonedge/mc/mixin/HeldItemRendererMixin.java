package dev.neonedge.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.mc.HandTransforms;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Satu-satunya mixin: mengubah cara item di tangan sendiri digambar (kosmetik). */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    // require = 0: bila mod lain mengubah method ini, fitur dilewati tanpa crash.
    @WrapOperation(
            method = "renderFirstPersonItem",
            require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem("
                    + "Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;"
                    + "Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;"
                    + "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"))
    private void neonedge$renderHeldItem(HeldItemRenderer renderer, LivingEntity entity, ItemStack stack,
                                         ItemDisplayContext context, MatrixStack matrices,
                                         OrderedRenderCommandQueue queue, int light, Operation<Void> original,
                                         @Local(argsOnly = true, ordinal = 2) float swingProgress) {
        ModConfig.ItemSettings settings = HandTransforms.settingsFor(stack);
        if (settings == null) {
            original.call(renderer, entity, stack, context, matrices, queue, light);
            return;
        }
        matrices.push();
        try {
            HandTransforms.apply(matrices, settings, swingProgress,
                    context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
            original.call(renderer, entity, stack, context, matrices, queue,
                    settings.glow ? HandTransforms.FULL_BRIGHT : light);
        } finally {
            matrices.pop();
        }
    }
}
