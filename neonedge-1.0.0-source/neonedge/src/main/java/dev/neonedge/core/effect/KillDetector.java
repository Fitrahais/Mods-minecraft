package dev.neonedge.core.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Menentukan kill di sisi client hanya dari data yang memang dikirim server:
 * entitas berubah menjadi mati setelah baru saja terkena damage dari pemain ini.
 * Tidak mengirim paket apa pun dan tidak mengubah gameplay.
 */
public final class KillDetector {
    /** Lama sebuah hit masih dihitung (tick). */
    public static final int HIT_WINDOW = 100;
    /** Lama ledakan anchor masih dikaitkan (tick). */
    public static final int AREA_WINDOW = 20;
    private static final int FORGET_AFTER = 400;

    /**
     * @param dead          entitas sedang dalam keadaan mati
     * @param damagedByMe   damage terakhir entitas berasal dari pemain ini
     */
    public record Observation(UUID id, double x, double y, double z, boolean dead, boolean damagedByMe) {
    }

    private static final class Track {
        long hitUntil = Long.MIN_VALUE;
        long lastSeen;
        boolean dead;
        boolean known;
    }

    private record Area(double x, double y, double z, double radius, long until) {
    }

    private final Map<UUID, Track> tracks = new HashMap<>();
    private final List<Area> areas = new ArrayList<>();

    /** Dipanggil saat pemain menyerang entitas secara langsung. */
    public void attacked(UUID id, long tick) {
        track(id, tick).hitUntil = tick + HIT_WINDOW;
    }

    /** Dipanggil saat pemain memakai respawn anchor (ledakannya tidak membawa nama penyerang). */
    public void area(double x, double y, double z, double radius, long tick) {
        areas.add(new Area(x, y, z, radius, tick + AREA_WINDOW));
    }

    /** Memproses keadaan semua entitas pada tick ini dan mengembalikan yang baru terbunuh. */
    public List<Observation> tick(long tick, List<Observation> observed) {
        areas.removeIf(a -> a.until < tick);
        List<Observation> kills = new ArrayList<>();
        for (Observation o : observed) {
            Track t = track(o.id(), tick);
            if (!o.dead()) {
                if (o.damagedByMe()) t.hitUntil = tick + HIT_WINDOW;
                for (Area a : areas) {
                    double dx = o.x() - a.x, dy = o.y() - a.y, dz = o.z() - a.z;
                    if (dx * dx + dy * dy + dz * dz <= a.radius * a.radius) {
                        t.hitUntil = Math.max(t.hitUntil, a.until);
                    }
                }
            } else if (!t.dead && t.known && (t.hitUntil >= tick || o.damagedByMe())) {
                // "known": pernah terlihat hidup, jadi mayat yang baru dimuat tidak dihitung.
                kills.add(o);
                t.hitUntil = Long.MIN_VALUE;
            }
            t.dead = o.dead();
            if (!o.dead()) t.known = true;
        }
        for (Iterator<Track> it = tracks.values().iterator(); it.hasNext(); ) {
            if (tick - it.next().lastSeen > FORGET_AFTER) it.remove();
        }
        return kills;
    }

    public void clear() {
        tracks.clear();
        areas.clear();
    }

    int trackedCount() {
        return tracks.size();
    }

    private Track track(UUID id, long tick) {
        Track t = tracks.computeIfAbsent(id, k -> new Track());
        t.lastSeen = tick;
        return t;
    }
}
