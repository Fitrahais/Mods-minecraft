package dev.neonedge.core.texture;

import java.io.IOException;
import java.io.InputStream;

/** Akses ke asset vanilla (path relatif terhadap assets/minecraft). */
public interface VanillaSource {
    /** Stream file vanilla, atau null bila tidak ada. Pemanggil menutup stream. */
    InputStream open(String path) throws IOException;
}
