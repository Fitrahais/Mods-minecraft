package dev.neonedge.mc;

import dev.neonedge.core.gui.ClientGui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;

import java.nio.file.Path;
import java.util.List;

/** Layar menu; semua logika ada di {@link ClientGui}. */
final class NeonEdgeScreen extends Screen {
    private final ClientGui gui;
    private final KeyBinding menuKey;

    NeonEdgeScreen(ClientGui gui, KeyBinding menuKey) {
        super(Text.literal("NeonEdge"));
        this.gui = gui;
        this.menuKey = menuKey;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        guard(() -> gui.draw(new McCanvas(context), width, height, mouseX, mouseY));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // Latar digambar sendiri oleh ClientGui (tanpa blur).
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        guard(() -> gui.mouseDown(click.x(), click.y(), click.button()));
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        guard(() -> gui.mouseDrag(click.x(), click.y()));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        guard(gui::mouseUp);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        guard(() -> gui.scroll(mouseX, mouseY, verticalAmount));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (!gui.isTyping() && menuKey.matchesKey(input)) {
            close();
            return true;
        }
        boolean[] handled = {false};
        guard(() -> handled[0] = gui.keyDown(input.key()));
        return handled[0] || super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        guard(() -> gui.charTyped(input.codepoint()));
        return true;
    }

    @Override
    public void onFilesDropped(List<Path> paths) {
        guard(() -> gui.filesDropped(paths));
    }

    @Override
    public void removed() {
        guard(gui::closed);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Bug di menu cukup menutup menu, bukan membuat game crash. */
    private void guard(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            NeonEdgeClient.LOGGER.error("Kesalahan pada menu NeonEdge", e);
            if (client != null && client.currentScreen == this) client.setScreen(null);
        }
    }
}
