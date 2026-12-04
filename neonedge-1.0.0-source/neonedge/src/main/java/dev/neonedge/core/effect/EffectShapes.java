package dev.neonedge.core.effect;

import dev.neonedge.core.config.ModConfig;
import dev.neonedge.core.texture.Colors;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Membentuk daftar partikel untuk setiap jenis kill effect. */
public final class EffectShapes {
    private static final int TICKS_PER_SECOND = 20;
    private static final double TAU = Math.PI * 2;

    private EffectShapes() {
    }

    /**
     * @param x,y,z   posisi kaki korban
     * @param density pengali jumlah partikel dari preset grafis
     */
    public static List<Particle> create(KillEffectType type, ModConfig.EffectSettings settings,
                                        ModConfig.Particles particles, double x, double y, double z,
                                        float intensity, float density, Random random) {
        Builder b = new Builder(x, y, z, settings.color, particles.dustSize, intensity * density, random);
        int ticks = Math.max(1, Math.round(settings.duration * TICKS_PER_SECOND));
        switch (type) {
            case LIGHTNING -> lightning(b, ticks);
            case EXPLOSION -> explosion(b, ticks);
            case CRYSTAL_SHATTER -> shatter(b, ticks);
            case SOUL -> soul(b, ticks);
            case FLAME -> flame(b, ticks);
            case BLOOD -> blood(b, ticks);
            case ELECTRIC -> electric(b, ticks);
            case SMOKE -> smoke(b, ticks);
            case NEON_RING -> neonRing(b, ticks);
            case CUSTOM -> custom(b, ticks, particles);
        }
        return b.out;
    }

    private static void lightning(Builder b, int ticks) {
        int strikes = Math.max(1, ticks / 8);
        for (int strike = 0; strike < strikes; strike++) {
            int delay = strike * 8;
            double px = 0, pz = 0;
            int segments = 10;
            for (int s = segments; s > 0; s--) {
                double nx = s == 1 ? 0 : (b.random.nextDouble() - 0.5) * 1.1;
                double nz = s == 1 ? 0 : (b.random.nextDouble() - 0.5) * 1.1;
                double y1 = s * 1.1, y2 = (s - 1) * 1.1;
                b.line(delay, ParticleKind.DUST, px, y1, pz, nx, y2, nz, b.count(9), b.color, 1.4f);
                if (b.random.nextInt(3) == 0) b.add(delay, ParticleKind.END_ROD, nx, y2, nz, 0, 0, 0);
                px = nx;
                pz = nz;
            }
            for (int i = 0; i < b.count(14); i++) {
                b.add(delay + 1, ParticleKind.SPARK, 0, 0.15, 0, b.spread(0.7), b.random.nextDouble() * 0.4, b.spread(0.7));
            }
        }
    }

    private static void explosion(Builder b, int ticks) {
        b.add(0, ParticleKind.EXPLOSION_BIG, 0, 1, 0, 0, 0, 0);
        for (int i = 0; i < b.count(6); i++) {
            b.add(b.random.nextInt(Math.max(1, ticks / 3)), ParticleKind.EXPLOSION, b.spread(1.5), 1 + b.spread(1), b.spread(1.5), 0, 0, 0);
        }
        int waves = 5;
        for (int wave = 0; wave < waves; wave++) {
            double radius = 0.6 + wave * 0.55;
            b.sphere(wave * Math.max(1, ticks / waves / 2), ParticleKind.DUST, 1, radius, b.count(28),
                    wave % 2 == 0 ? b.color : Colors.mix(b.color, 0xFFF2B0, 0.6f), 1.5f);
        }
        for (int i = 0; i < b.count(20); i++) {
            b.add(2, ParticleKind.SMOKE, b.spread(0.8), 0.8 + b.spread(0.6), b.spread(0.8), b.spread(0.08), 0.05, b.spread(0.08));
        }
    }

    private static void shatter(Builder b, int ticks) {
        for (int i = 0; i < b.count(40); i++) {
            b.add(0, ParticleKind.CRYSTAL_SHARD, b.spread(0.7), 0.3 + b.random.nextDouble() * 1.5, b.spread(0.7),
                    b.spread(0.5), b.random.nextDouble() * 0.4, b.spread(0.5));
        }
        int rays = Math.max(3, b.count(12));
        int steps = 7;
        for (int r = 0; r < rays; r++) {
            double[] dir = b.direction();
            for (int s = 1; s <= steps; s++) {
                double d = s * 0.32;
                b.dust((s - 1) * Math.max(1, ticks / steps / 2), dir[0] * d, 1 + dir[1] * d, dir[2] * d,
                        Colors.mix(b.color, 0xFFFFFF, s / (float) steps * 0.7f), 1.2f - s * 0.1f);
            }
        }
    }

    private static void soul(Builder b, int ticks) {
        for (int t = 0; t < ticks; t++) {
            double progress = t / (double) ticks;
            double angle = progress * TAU * 3;
            double radius = 0.9 * (1 - progress * 0.6);
            for (int arm = 0; arm < 2; arm++) {
                double a = angle + arm * Math.PI;
                b.dust(t, Math.cos(a) * radius, progress * 3.2, Math.sin(a) * radius, b.color, 1.1f);
            }
            if (b.chance(0.5)) {
                b.add(t, ParticleKind.SOUL, b.spread(0.8), 0.3 + progress * 1.5, b.spread(0.8), 0, 0.07, 0);
            }
            if (b.chance(0.4)) {
                b.add(t, ParticleKind.SOUL_FLAME, b.spread(1.0), 0.1, b.spread(1.0), 0, 0.03, 0);
            }
        }
    }

    private static void flame(Builder b, int ticks) {
        for (int t = 0; t < ticks; t++) {
            double progress = t / (double) ticks;
            int arms = Math.max(1, b.count(3));
            for (int arm = 0; arm < arms; arm++) {
                double a = progress * TAU * 4 + arm * TAU / arms;
                double radius = 0.75;
                b.add(t, ParticleKind.FLAME, Math.cos(a) * radius, progress * 2.6, Math.sin(a) * radius, 0, 0.02, 0);
                b.dust(t, Math.cos(a) * radius * 0.7, progress * 2.6, Math.sin(a) * radius * 0.7, b.color, 1.3f);
            }
        }
        for (int i = 0; i < b.count(30); i++) {
            double a = i * TAU / Math.max(1, b.count(30));
            b.add(0, ParticleKind.FLAME, Math.cos(a) * 0.3, 0.1, Math.sin(a) * 0.3, Math.cos(a) * 0.15, 0.01, Math.sin(a) * 0.15);
        }
    }

    private static void blood(Builder b, int ticks) {
        int bursts = Math.max(1, Math.min(4, ticks / 6));
        for (int burst = 0; burst < bursts; burst++) {
            for (int i = 0; i < b.count(18); i++) {
                b.add(burst * 3, ParticleKind.BLOOD, b.spread(0.5), 0.8 + b.spread(0.6), b.spread(0.5),
                        b.spread(0.3), b.random.nextDouble() * 0.25, b.spread(0.3));
            }
            for (int i = 0; i < b.count(10); i++) {
                b.dust(burst * 3, b.spread(1.2), 0.9 + b.spread(1.0), b.spread(1.2), b.color, 1.0f);
            }
        }
    }

    private static void electric(Builder b, int ticks) {
        for (int t = 0; t < ticks; t += 3) {
            int arcs = Math.max(1, b.count(3));
            for (int arc = 0; arc < arcs; arc++) {
                double[] from = {b.spread(1.0), 0.2 + b.random.nextDouble() * 1.8, b.spread(1.0)};
                double[] mid = {b.spread(1.8), 0.2 + b.random.nextDouble() * 1.8, b.spread(1.8)};
                double[] to = {b.spread(1.0), 0.2 + b.random.nextDouble() * 1.8, b.spread(1.0)};
                b.line(t, ParticleKind.DUST, from[0], from[1], from[2], mid[0], mid[1], mid[2], 6, b.color, 0.7f);
                b.line(t, ParticleKind.DUST, mid[0], mid[1], mid[2], to[0], to[1], to[2], 6, b.color, 0.7f);
                b.add(t, ParticleKind.SPARK, to[0], to[1], to[2], b.spread(0.4), b.spread(0.4), b.spread(0.4));
            }
        }
    }

    private static void smoke(Builder b, int ticks) {
        for (int t = 0; t < ticks; t += 2) {
            for (int i = 0; i < b.count(5); i++) {
                b.add(t, ParticleKind.SMOKE, b.spread(1.0), 0.1 + b.random.nextDouble() * 1.4, b.spread(1.0),
                        b.spread(0.04), 0.05, b.spread(0.04));
            }
            if (b.chance(0.8)) b.dust(t, b.spread(1.2), b.random.nextDouble() * 2, b.spread(1.2), b.color, 2.0f);
        }
    }

    private static void neonRing(Builder b, int ticks) {
        int rings = 4;
        int steps = Math.max(2, Math.min(10, ticks / 3));
        for (int ring = 0; ring < rings; ring++) {
            for (int s = 0; s < steps; s++) {
                double radius = 0.4 + 2.2 * (s + 1) / steps;
                int delay = ring * Math.max(1, ticks / rings / 2) + s * Math.max(1, ticks / steps / 2);
                int color = Colors.mix(b.color, 0xFFFFFF, ring % 2 == 0 ? 0f : 0.45f);
                b.ring(delay, ParticleKind.DUST, 0.1 + ring * 0.55, radius, b.count(18), color, 1.0f);
            }
        }
    }

    private static void custom(Builder b, int ticks, ModConfig.Particles p) {
        int total = Math.max(1, b.count(p.customCount));
        for (int i = 0; i < total; i++) {
            double f = i / (double) total;
            int delay = (int) (f * ticks);
            switch (p.customShape) {
                case SPHERE -> {
                    double[] d = b.direction();
                    b.custom(delay / 3, p.customParticle, d[0] * 1.3, 1 + d[1] * 1.3, d[2] * 1.3, d[0] * 0.05, d[1] * 0.05, d[2] * 0.05);
                }
                case RING -> {
                    double a = f * TAU * 3;
                    double radius = 0.5 + 1.8 * f;
                    b.custom(delay, p.customParticle, Math.cos(a) * radius, 0.2, Math.sin(a) * radius, 0, 0.02, 0);
                }
                case HELIX -> {
                    double a = f * TAU * 5;
                    b.custom(delay, p.customParticle, Math.cos(a) * 0.9, f * 3, Math.sin(a) * 0.9, 0, 0.01, 0);
                }
                case FOUNTAIN -> b.custom(delay, p.customParticle, 0, 1.2, 0, b.spread(0.25), 0.2 + b.random.nextDouble() * 0.25, b.spread(0.25));
            }
        }
        // Aksen berwarna agar pilihan warna tetap terlihat.
        b.ring(0, ParticleKind.DUST, 0.1, 1.2, b.count(20), b.color, 1.2f);
    }

    private static final class Builder {
        final List<Particle> out = new ArrayList<>();
        final double x, y, z;
        final int color;
        final float dustScale;
        final float amount;
        final Random random;

        Builder(double x, double y, double z, int color, float dustScale, float amount, Random random) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.color = color;
            this.dustScale = dustScale;
            this.amount = amount;
            this.random = random;
        }

        int count(int base) {
            return Math.max(1, Math.round(base * amount));
        }

        boolean chance(double base) {
            return random.nextDouble() < base * amount;
        }

        /** Nilai acak simetris pada [-width/2, width/2]. */
        double spread(double width) {
            return (random.nextDouble() - 0.5) * width;
        }

        double[] direction() {
            double theta = random.nextDouble() * TAU;
            double u = random.nextDouble() * 2 - 1;
            double s = Math.sqrt(1 - u * u);
            return new double[]{s * Math.cos(theta), u, s * Math.sin(theta)};
        }

        void add(int delay, ParticleKind kind, double dx, double dy, double dz, double vx, double vy, double vz) {
            out.add(new Particle(delay, kind, x + dx, y + dy, z + dz, vx, vy, vz, color, dustScale, null));
        }

        void custom(int delay, String id, double dx, double dy, double dz, double vx, double vy, double vz) {
            out.add(new Particle(delay, ParticleKind.CUSTOM, x + dx, y + dy, z + dz, vx, vy, vz, color, dustScale, id));
        }

        void dust(int delay, double dx, double dy, double dz, int rgb, float size) {
            out.add(new Particle(delay, ParticleKind.DUST, x + dx, y + dy, z + dz, 0, 0, 0, rgb, size * dustScale, null));
        }

        void line(int delay, ParticleKind kind, double x1, double y1, double z1,
                  double x2, double y2, double z2, int points, int rgb, float size) {
            for (int i = 0; i < points; i++) {
                double t = i / (double) points;
                out.add(new Particle(delay, kind, x + x1 + (x2 - x1) * t, y + y1 + (y2 - y1) * t,
                        z + z1 + (z2 - z1) * t, 0, 0, 0, rgb, size * dustScale, null));
            }
        }

        void ring(int delay, ParticleKind kind, double height, double radius, int points, int rgb, float size) {
            for (int i = 0; i < points; i++) {
                double a = i * TAU / points;
                out.add(new Particle(delay, kind, x + Math.cos(a) * radius, y + height, z + Math.sin(a) * radius,
                        0, 0, 0, rgb, size * dustScale, null));
            }
        }

        void sphere(int delay, ParticleKind kind, double height, double radius, int points, int rgb, float size) {
            for (int i = 0; i < points; i++) {
                double[] d = direction();
                out.add(new Particle(delay, kind, x + d[0] * radius, y + height + d[1] * radius, z + d[2] * radius,
                        0, 0, 0, rgb, size * dustScale, null));
            }
        }
    }
}
