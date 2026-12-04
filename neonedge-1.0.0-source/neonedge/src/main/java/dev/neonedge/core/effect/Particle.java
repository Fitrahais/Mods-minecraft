package dev.neonedge.core.effect;

/**
 * Satu partikel terjadwal.
 *
 * @param delay    tick sebelum muncul
 * @param x        posisi dunia
 * @param color    RGB (dipakai DUST)
 * @param size     skala (dipakai DUST)
 * @param customId id partikel untuk CUSTOM
 */
public record Particle(int delay, ParticleKind kind, double x, double y, double z,
                       double vx, double vy, double vz, int color, float size, String customId) {
}
