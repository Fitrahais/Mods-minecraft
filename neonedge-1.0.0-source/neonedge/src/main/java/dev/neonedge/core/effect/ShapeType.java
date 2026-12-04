package dev.neonedge.core.effect;

public enum ShapeType {
    SPHERE("Sphere"),
    RING("Ring"),
    HELIX("Helix"),
    FOUNTAIN("Fountain");

    public final String label;

    ShapeType(String label) {
        this.label = label;
    }
}
