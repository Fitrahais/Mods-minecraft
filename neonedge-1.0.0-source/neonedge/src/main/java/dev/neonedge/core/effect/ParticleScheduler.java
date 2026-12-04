package dev.neonedge.core.effect;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Antrian partikel dengan batas per tick. Partikel yang melebihi anggaran dibuang,
 * bukan ditunda, supaya tidak menumpuk dan membebani frame berikutnya.
 */
public final class ParticleScheduler {
    public static final int MAX_QUEUED = 6000;

    private final TreeMap<Long, List<Particle>> queue = new TreeMap<>();
    private long now;
    private int queued;
    private int lastEmitted;
    private long totalDropped;

    public void add(List<Particle> particles) {
        for (Particle p : particles) {
            if (queued >= MAX_QUEUED) {
                totalDropped++;
                continue;
            }
            queue.computeIfAbsent(now + Math.max(0, p.delay()), k -> new ArrayList<>()).add(p);
            queued++;
        }
    }

    /** Mengembalikan partikel yang jatuh tempo pada tick ini. */
    public List<Particle> tick(int budget) {
        List<Particle> due = new ArrayList<>();
        Map.Entry<Long, List<Particle>> entry;
        while ((entry = queue.firstEntry()) != null && entry.getKey() <= now) {
            queue.pollFirstEntry();
            due.addAll(entry.getValue());
        }
        queued -= due.size();
        now++;
        if (due.size() > budget) {
            totalDropped += due.size() - budget;
            // Ambil merata supaya bentuk efek tetap utuh.
            List<Particle> sampled = new ArrayList<>(budget);
            double step = due.size() / (double) budget;
            for (int i = 0; i < budget; i++) sampled.add(due.get((int) (i * step)));
            due = sampled;
        }
        lastEmitted = due.size();
        return due;
    }

    public void clear() {
        queue.clear();
        queued = 0;
        lastEmitted = 0;
    }

    public int queued() { return queued; }
    public int lastEmitted() { return lastEmitted; }
    public long totalDropped() { return totalDropped; }
}
