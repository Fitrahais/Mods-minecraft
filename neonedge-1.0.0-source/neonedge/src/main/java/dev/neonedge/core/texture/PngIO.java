package dev.neonedge.core.texture;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

/** Membaca dan menulis PNG. */
public final class PngIO {
    public static final int MAX_SIDE = 1024;
    private static final int MAX_BYTES = 8 * 1024 * 1024;

    private PngIO() {
    }

    public static Pixels read(InputStream stream) throws IOException {
        byte[] data = stream.readNBytes(MAX_BYTES + 1);
        if (data.length > MAX_BYTES) throw new IOException("File PNG lebih besar dari 8 MB");
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Bukan file gambar");
            ImageReader reader = readers.next();
            try {
                if (!"png".equalsIgnoreCase(reader.getFormatName())) throw new IOException("Bukan file PNG");
                reader.setInput(input);
                // Cek dimensi sebelum decode supaya file raksasa tidak menghabiskan memori.
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w > MAX_SIDE || h > MAX_SIDE * 8) throw new IOException("Gambar terlalu besar: " + w + "x" + h);
                return convert(reader.read(0));
            } finally {
                reader.dispose();
            }
        }
    }

    private static Pixels convert(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        Pixels out = new Pixels(w, h);
        ColorModel model = image.getColorModel();
        boolean gray = !(model instanceof IndexColorModel) && model.getNumColorComponents() == 1;
        if (!gray) {
            image.getRGB(0, 0, w, h, out.argb, 0, w);
            return out;
        }
        // getRGB() menerapkan konversi gamma pada PNG grayscale; baca sampel mentah.
        Raster raster = image.getRaster();
        int bits = model.getComponentSize(0);
        int max = (1 << bits) - 1;
        boolean hasAlpha = raster.getNumBands() > 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = raster.getSample(x, y, 0) * 255 / max;
                int a = hasAlpha ? raster.getSample(x, y, 1) * 255 / max : 255;
                out.set(x, y, (a << 24) | (v << 16) | (v << 8) | v);
            }
        }
        return out;
    }

    public static byte[] write(Pixels pixels) throws IOException {
        BufferedImage image = new BufferedImage(pixels.width, pixels.height, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, pixels.width, pixels.height, pixels.argb, 0, pixels.width);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", out)) throw new IOException("Encoder PNG tidak tersedia");
        return out.toByteArray();
    }
}
