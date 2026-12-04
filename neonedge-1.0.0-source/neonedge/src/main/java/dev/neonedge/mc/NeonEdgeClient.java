package dev.neonedge.mc;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.effect.ComboTracker;
import dev.neonedge.core.effect.KillEffectEngine;
import dev.neonedge.core.gui.ClientGui;
import dev.neonedge.core.gui.Hud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Titik masuk mod: menghubungkan event Fabric dengan logika inti. */
public final class NeonEdgeClient implements ClientModInitializer {
    public static final String MOD_ID = "neonedge";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    /** Texture contoh yang disalin ke folder import saat pertama kali jalan. */
    private static final String[] PRESETS = {"neon_sword.png", "plasma_spear.png", "void_anchor.png"};

    private static ConfigManager configs;

    private KillEffectEngine engine;
    private ClientGui gui;
    private McKillTracker tracker;
    private McEffects effects;
    private KeyBinding menuKey;
    private boolean tickErrorLogged;
    private boolean hudErrorLogged;

    /** Dipakai mixin; null sebelum mod selesai diinisialisasi. */
    public static ConfigManager configs() {
        return configs;
    }

    @Override
    public void onInitializeClient() {
        ConfigManager manager = new ConfigManager(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID));
        manager.init();
        copyPresets(manager.texturesDir());
        configs = manager;

        engine = new KillEffectEngine(manager::config, new ComboTracker(manager.totalKills(), manager.bestCombo()));
        effects = new McEffects(manager);
        tracker = new McKillTracker(manager, engine, effects);
        gui = new ClientGui(new McHost(manager, engine, effects));

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.neonedge.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player) {
                tracker.attacked(entity);
            }
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player) {
                tracker.usedBlock(world, hitResult.getBlockPos());
            }
            return ActionResult.PASS;
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            tracker.clear();
            effects.clear();
            engine.disconnect();
            saveStats();
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveStats());

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "kill_hud"), (context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden || client.currentScreen instanceof NeonEdgeScreen) {
                return;
            }
            try {
                Hud.draw(new McCanvas(context), context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                        configs.config(), engine, System.nanoTime() / 1_000_000L);
            } catch (RuntimeException e) {
                if (!hudErrorLogged) LOGGER.error("Gagal menggambar HUD", e);
                hudErrorLogged = true;
            }
        });
    }

    private void tick(MinecraftClient client) {
        try {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    gui.opened();
                    client.setScreen(new NeonEdgeScreen(gui, menuKey));
                }
            }
            if (client.world == null || client.player == null || client.isPaused()) return;
            tracker.tick(client);
            effects.spawn(client, engine.tick());
            effects.tridentTrail(client);
        } catch (RuntimeException e) {
            // Kesalahan efek visual tidak boleh menjatuhkan game.
            if (!tickErrorLogged) LOGGER.error("Kesalahan saat tick NeonEdge", e);
            tickErrorLogged = true;
        }
    }

    private void saveStats() {
        configs.setStats(engine.combo().totalKills(), engine.combo().bestCombo());
        configs.saveState();
    }

    private static void copyPresets(Path directory) {
        for (String name : PRESETS) {
            Path target = directory.resolve(name);
            if (Files.exists(target)) continue;
            try (InputStream in = NeonEdgeClient.class.getResourceAsStream("/assets/neonedge/presets/" + name)) {
                if (in != null) {
                    Files.createDirectories(directory);
                    Files.copy(in, target);
                }
            } catch (IOException e) {
                LOGGER.warn("Tidak bisa menyalin preset {}", name, e);
            }
        }
    }
}
