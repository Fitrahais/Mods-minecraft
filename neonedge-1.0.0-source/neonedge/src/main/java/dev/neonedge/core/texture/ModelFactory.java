package dev.neonedge.core.texture;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Membuat file model JSON Minecraft. */
public final class ModelFactory {
    private ModelFactory() {
    }

    // Transformasi bawaan model item/handheld vanilla: {rotasi, translasi, skala}.
    private static final float[][] THIRD = {{0, -90, 55}, {0, 4.0f, 0.5f}, {0.85f}};
    private static final float[][] FIRST = {{0, -90, 25}, {1.13f, 3.2f, 1.13f}, {0.68f}};
    /** Posisi gagang pedang relatif terhadap pusat sprite, dalam piksel. */
    private static final float[] GRIP = {-5f, -5f, 0f};

    /** Sword dengan panjang berbeda; gagang tetap berada di tangan. */
    public static String sword(String itemName, float scale) {
        JsonObject root = new JsonObject();
        root.addProperty("parent", "minecraft:item/handheld");
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", "minecraft:item/" + itemName);
        root.add("textures", textures);
        JsonObject display = new JsonObject();
        addScaled(display, "thirdperson_righthand", THIRD, scale, false);
        addScaled(display, "thirdperson_lefthand", THIRD, scale, true);
        addScaled(display, "firstperson_righthand", FIRST, scale, false);
        addScaled(display, "firstperson_lefthand", FIRST, scale, true);
        root.add("display", display);
        return pretty(root);
    }

    private static void addScaled(JsonObject display, String name, float[][] base, float factor, boolean left) {
        float[] rotation = base[0];
        float[] translation = base[1];
        float s = base[2][0];
        float[] delta = gripDelta(rotation, s, factor);
        // Entri tangan kiri dicerminkan oleh game: rotasi Y/Z dan translasi X dibalik.
        float[] rot = left ? new float[]{rotation[0], -rotation[1], -rotation[2]} : rotation;
        float[] moved = {
                translation[0] + (left ? -delta[0] : delta[0]),
                translation[1] + delta[1],
                translation[2] + delta[2]};
        JsonObject entry = new JsonObject();
        entry.add("rotation", vec(rot[0], rot[1], rot[2]));
        entry.add("translation", vec(moved[0], moved[1], moved[2]));
        entry.add("scale", vec(s * factor, s * factor, s * factor));
        display.add(name, entry);
    }

    /** Pergeseran translasi agar titik gagang diam saat skala dikalikan {@code factor}. */
    static float[] gripDelta(float[] rotationDeg, float scale, float factor) {
        float k = scale * (1f - factor);
        return rotate(rotationDeg, new float[]{GRIP[0] * k, GRIP[1] * k, GRIP[2] * k});
    }

    /** Rotasi XYZ (Rx * Ry * Rz * v), urutan yang sama dengan transformasi item Minecraft. */
    static float[] rotate(float[] deg, float[] v) {
        double x = v[0], y = v[1], z = v[2];
        double c = Math.cos(Math.toRadians(deg[2])), s = Math.sin(Math.toRadians(deg[2]));
        double nx = x * c - y * s, ny = x * s + y * c;
        x = nx;
        y = ny;
        c = Math.cos(Math.toRadians(deg[1]));
        s = Math.sin(Math.toRadians(deg[1]));
        nx = x * c + z * s;
        double nz = -x * s + z * c;
        x = nx;
        z = nz;
        c = Math.cos(Math.toRadians(deg[0]));
        s = Math.sin(Math.toRadians(deg[0]));
        ny = y * c - z * s;
        nz = y * s + z * c;
        return new float[]{(float) x, (float) ny, (float) nz};
    }

    /** End Crystal 3D: permata bertingkat dengan empat pecahan yang melayang. */
    public static String crystal3d(boolean glow) {
        JsonObject root = new JsonObject();
        root.addProperty("gui_light", "front");
        JsonObject textures = new JsonObject();
        textures.addProperty("core", "neonedge:item/crystal_core");
        textures.addProperty("frame", "neonedge:item/crystal_frame");
        textures.addProperty("particle", "neonedge:item/crystal_core");
        root.add("textures", textures);

        JsonArray elements = new JsonArray();
        // {lebar, y bawah, y atas}
        float[][] tiers = {{2, 1, 3}, {4, 3, 5}, {6, 5, 7}, {8, 7, 9}, {6, 9, 11}, {4, 11, 13}, {2, 13, 15}};
        for (float[] tier : tiers) {
            float lo = 8 - tier[0] / 2f;
            float hi = 8 + tier[0] / 2f;
            elements.add(cube(lo, tier[1], lo, hi, tier[2], hi, "#core", 45f, glow));
        }
        elements.add(cube(0.5f, 7, 7.5f, 1.5f, 11, 8.5f, "#frame", 0f, glow));
        elements.add(cube(14.5f, 5, 7.5f, 15.5f, 9, 8.5f, "#frame", 0f, glow));
        elements.add(cube(7.5f, 5, 0.5f, 8.5f, 9, 1.5f, "#frame", 0f, glow));
        elements.add(cube(7.5f, 7, 14.5f, 8.5f, 11, 15.5f, "#frame", 0f, glow));
        root.add("elements", elements);

        JsonObject display = new JsonObject();
        display.add("gui", transform(new float[]{25, 20, 0}, new float[]{0, 0, 0}, 0.95f));
        display.add("ground", transform(new float[]{0, 0, 0}, new float[]{0, 3, 0}, 0.45f));
        display.add("fixed", transform(new float[]{0, 0, 0}, new float[]{0, 0, 0}, 0.8f));
        display.add("thirdperson_righthand", transform(new float[]{20, 45, 0}, new float[]{0, 3, 1}, 0.4f));
        display.add("thirdperson_lefthand", transform(new float[]{20, 45, 0}, new float[]{0, 3, 1}, 0.4f));
        display.add("firstperson_righthand", transform(new float[]{0, 25, 0}, new float[]{0, 3, 0}, 0.45f));
        display.add("firstperson_lefthand", transform(new float[]{0, 25, 0}, new float[]{0, 3, 0}, 0.45f));
        root.add("display", display);
        return pretty(root);
    }

    private static JsonObject cube(float x1, float y1, float z1, float x2, float y2, float z2,
                                   String texture, float angle, boolean glow) {
        JsonObject element = new JsonObject();
        element.add("from", vec(x1, y1, z1));
        element.add("to", vec(x2, y2, z2));
        if (angle != 0f) {
            JsonObject rotation = new JsonObject();
            rotation.add("origin", vec(8, 8, 8));
            rotation.addProperty("axis", "y");
            rotation.addProperty("angle", angle);
            element.add("rotation", rotation);
        }
        if (glow) element.addProperty("light_emission", 15);
        JsonObject faces = new JsonObject();
        for (String face : new String[]{"north", "south", "east", "west", "up", "down"}) {
            boolean vertical = face.equals("up") || face.equals("down");
            boolean alongZ = face.equals("east") || face.equals("west");
            float u1 = alongZ ? z1 : x1;
            float u2 = alongZ ? z2 : x2;
            float v1 = vertical ? z1 : 16 - y2;
            float v2 = vertical ? z2 : 16 - y1;
            JsonObject f = new JsonObject();
            JsonArray uv = new JsonArray();
            uv.add(u1);
            uv.add(v1);
            uv.add(u2);
            uv.add(v2);
            f.add("uv", uv);
            f.addProperty("texture", texture);
            faces.add(face, f);
        }
        element.add("faces", faces);
        return element;
    }

    private static JsonObject transform(float[] rotation, float[] translation, float scale) {
        JsonObject o = new JsonObject();
        o.add("rotation", vec(rotation[0], rotation[1], rotation[2]));
        o.add("translation", vec(translation[0], translation[1], translation[2]));
        o.add("scale", vec(scale, scale, scale));
        return o;
    }

    private static JsonArray vec(float x, float y, float z) {
        JsonArray array = new JsonArray();
        array.add(round(x));
        array.add(round(y));
        array.add(round(z));
        return array;
    }

    private static float round(float v) {
        float r = Math.round(v * 1000f) / 1000f;
        return r == 0f ? 0f : r;
    }

    private static String pretty(JsonObject object) {
        return new GsonBuilder().setPrettyPrinting().create().toJson(object);
    }
}
