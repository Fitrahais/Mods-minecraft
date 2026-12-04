package dev.neonedge.mc;

import dev.neonedge.core.config.ConfigManager;
import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.effect.Particle;
import dev.neonedge.core.effect.SoundRequest;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Memunculkan partikel vanilla dan memutar suara. Semuanya hanya di client. */
final class McEffects {
    private static final double TRIDENT_OWN_DISTANCE_SQ = 25;

    private final ConfigManager configs;
    private final Random random = Random.create();
    /** id entitas trident -> apakah dilempar dari dekat pemain. */
    private final Map<Integer, Boolean> tridents = new HashMap<>();

    McEffects(ConfigManager configs) {
        this.configs = configs;
    }

    void spawn(MinecraftClient client, List<Particle> particles) {
        if (particles.isEmpty() || client.world == null || client.player == null) return;
        double max = configs.config().effectiveDistance();
        for (Particle p : particles) {
            if (client.player.squaredDistanceTo(p.x(), p.y(), p.z()) > max * max) continue;
            client.world.addParticleClient(effect(p), p.x(), p.y(), p.z(), p.vx(), p.vy(), p.vz());
        }
    }

    private static ParticleEffect effect(Particle p) {
        return switch (p.kind()) {
            case DUST -> new DustParticleEffect(p.color(), Math.min(4f, p.size()));
            case FLAME -> ParticleTypes.FLAME;
            case SOUL_FLAME -> ParticleTypes.SOUL_FIRE_FLAME;
            case SOUL -> ParticleTypes.SOUL;
            case SMOKE -> ParticleTypes.LARGE_SMOKE;
            case SPARK -> ParticleTypes.ELECTRIC_SPARK;
            case END_ROD -> ParticleTypes.END_ROD;
            case EXPLOSION -> ParticleTypes.EXPLOSION;
            case EXPLOSION_BIG -> ParticleTypes.EXPLOSION_EMITTER;
            case CRYSTAL_SHARD -> new BlockStateParticleEffect(ParticleTypes.BLOCK,
                    Blocks.AMETHYST_BLOCK.getDefaultState());
            case BLOOD -> new BlockStateParticleEffect(ParticleTypes.BLOCK,
                    Blocks.REDSTONE_BLOCK.getDefaultState());
            case CUSTOM -> custom(p.customId());
        };
    }

    private static ParticleEffect custom(String name) {
        Identifier id = name == null ? null : Identifier.tryParse(name);
        if (id != null && Registries.PARTICLE_TYPE.containsId(id)) {
            ParticleType<?> type = Registries.PARTICLE_TYPE.get(id);
            if (type instanceof SimpleParticleType simple) return simple;
        }
        return ParticleTypes.END_ROD;
    }

    /** Jejak cahaya untuk trident yang dilempar pemain sendiri. */
    void tridentTrail(MinecraftClient client) {
        ModConfig config = configs.config();
        if (!config.particles.tridentTrail || client.world == null || client.player == null) return;
        ModConfig.ItemSettings trident = config.items.get("trident");
        if (trident == null || !trident.enabled || !trident.glow) return;
        for (Entity entity : client.world.getEntities()) {
            if (entity.getType() != EntityType.TRIDENT) continue;
            boolean own = tridents.computeIfAbsent(entity.getId(), id -> client.player.squaredDistanceTo(
                    entity.getX(), entity.getY(), entity.getZ()) < TRIDENT_OWN_DISTANCE_SQ);
            if (own && entity.getVelocity().lengthSquared() > 0.05) {
                client.world.addParticleClient(new DustParticleEffect(trident.tintColor, 1.2f),
                        entity.getX(), entity.getY(), entity.getZ(), 0, 0, 0);
            }
        }
        if (tridents.size() > 64) tridents.clear();
    }

    void play(SoundRequest request) {
        Identifier id = Identifier.tryParse(request.id());
        if (id == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        double x = client.player != null ? client.player.getX() : 0;
        double y = client.player != null ? client.player.getEyeY() : 0;
        double z = client.player != null ? client.player.getZ() : 0;
        // Diputar di posisi pemain agar selalu terdengar.
        client.getSoundManager().play(new PositionedSoundInstance(SoundEvent.of(id), SoundCategory.PLAYERS,
                request.volume(), request.pitch(), random, x, y, z));
    }

    void clear() {
        tridents.clear();
    }
}
