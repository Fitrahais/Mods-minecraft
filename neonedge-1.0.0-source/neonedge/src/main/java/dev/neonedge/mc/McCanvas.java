package dev.neonedge.mc;

import dev.neonedge.core.gui.Canvas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Adapter {@link Canvas} ke DrawContext Minecraft. */
final class McCanvas implements Canvas {
    private final DrawContext context;

    McCanvas(DrawContext context) {
        this.context = context;
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int argb) {
        context.fill(x1, y1, x2, y2, argb);
    }

    @Override
    public void text(String text, int x, int y, int argb) {
        context.drawText(MinecraftClient.getInstance().textRenderer, text, x, y, argb, false);
    }

    @Override
    public int textWidth(String text) {
        return MinecraftClient.getInstance().textRenderer.getWidth(text);
    }

    @Override
    public void pushClip(int x1, int y1, int x2, int y2) {
        context.enableScissor(x1, y1, x2, y2);
    }

    @Override
    public void popClip() {
        context.disableScissor();
    }
}
