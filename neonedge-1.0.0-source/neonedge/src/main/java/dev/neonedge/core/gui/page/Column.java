package dev.neonedge.core.gui.page;

import dev.neonedge.core.gui.widget.Widget;

import java.util.List;

/**
 * @param key        kunci posisi scroll
 * @param weight     porsi lebar
 * @param filterable true bila search bar menyaring kolom ini
 */
public record Column(String key, float weight, boolean filterable, List<Widget> widgets) {
}
