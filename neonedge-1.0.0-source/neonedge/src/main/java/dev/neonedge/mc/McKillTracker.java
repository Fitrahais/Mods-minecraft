package dev.neonedge.mc;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.effect.KillDetector;
import dev.neonedge.core.effect.KillEffectEngine;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Mengamati keadaan entitas yang sudah ada di client. Tidak mengirim paket,
 * tidak membidik, dan tidak mengotomatisasi input.
 */
final class McKillTracker {
    private static final double ANCHOR_RADIUS = 8;

    private final ConfigManager configs;
    private final KillEffectEngine engine;
    private final McEffects effects;
    private final KillDetector detector = new KillDetector();
    private Object world;
    private boolean selfDead;
    private long tick;

    McKillTracker(ConfigManager configs, KillEffectEngine engine, McEffects effects) {
        this.configs = configs;
        this.engine = engine;
        this.effects = effects;
    }

    void attacked(Entity entity) {
        if (entity instanceof LivingEntity) detector.attacked(entity.getUuid(), tick);
    }

    void usedBlock(World current, BlockPos pos) {
        if (current.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) {
            detector.area(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ANCHOR_RADIUS, tick);
        }
    }

    void tick(MinecraftClient client) {
        tick++;
        ClientPlayerEntity self = client.player;
        if (self == null || client.world == null) return;
        if (world != client.world) {
            detector.clear();
            effects.clear();
            engine.scheduler().clear();
            world = client.world;
        }
        if (self.isDead() && !selfDead) engine.combo().died();
        selfDead = self.isDead();

        boolean mobs = configs.config().kill.countMobs;
        List<KillDetector.Observation> observed = new ArrayList<>();
        for (Entity entity : client.world.getEntities()) {
            if (entity == self || !(entity instanceof LivingEntity living)) continue;
            if (!(living instanceof PlayerEntity) && !(mobs && living instanceof MobEntity)) continue;
            DamageSource source = living.getRecentDamageSource();
            boolean mine = source != null && source.getAttacker() == self;
            observed.add(new KillDetector.Observation(living.getUuid(), living.getX(), living.getY(),
                    living.getZ(), living.isDead(), mine));
        }
        for (KillDetector.Observation kill : detector.tick(tick, observed)) {
            engine.onKill(kill.x(), kill.y(), kill.z()).forEach(effects::play);
            configs.setStats(engine.combo().totalKills(), engine.combo().bestCombo());
            configs.saveState();
        }
    }

    void clear() {
        detector.clear();
        world = null;
        selfDead = false;
    }
}
