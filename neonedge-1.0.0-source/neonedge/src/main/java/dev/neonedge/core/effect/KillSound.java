package dev.neonedge.core.effect;

public enum KillSound {
    NONE("Tanpa suara", null),
    ZAP("Zap", "neonedge:kill.zap"),
    BOOM("Boom", "neonedge:kill.boom"),
    SHATTER("Shatter", "neonedge:kill.shatter"),
    SOUL("Soul", "neonedge:kill.soul"),
    CHIME("Chime", "neonedge:kill.chime"),
    VANILLA("Suara vanilla", null),
    CUSTOM("File .ogg sendiri", "neonedge:kill.custom");

    public final String label;
    public final String id;

    KillSound(String label, String id) {
        this.label = label;
        this.id = id;
    }
}
