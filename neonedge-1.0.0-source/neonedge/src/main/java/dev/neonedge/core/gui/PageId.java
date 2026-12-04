package dev.neonedge.core.gui;

import dev.neonedge.core.gui.page.Column;
import dev.neonedge.core.gui.page.ConfigPage;
import dev.neonedge.core.gui.page.HomePage;
import dev.neonedge.core.gui.page.KillEffectsPage;
import dev.neonedge.core.gui.page.ParticlePage;
import dev.neonedge.core.gui.page.PerformancePage;
import dev.neonedge.core.gui.page.SoundPage;
import dev.neonedge.core.gui.page.TexturePage;
import dev.neonedge.core.gui.page.WeaponPage;

import java.util.List;
import java.util.function.Function;

public enum PageId {
    HOME("Home", HomePage::build),
    TEXTURES("Texture Manager", TexturePage::build),
    WEAPONS("Weapon Customization", WeaponPage::build),
    KILL_EFFECTS("Kill Effects", KillEffectsPage::build),
    PARTICLES("Particle Settings", ParticlePage::build),
    SOUNDS("Sound Settings", SoundPage::build),
    PERFORMANCE("Performance", PerformancePage::build),
    CONFIGS("Configurations", ConfigPage::build);

    public final String title;
    private final Function<ClientGui, List<Column>> builder;

    PageId(String title, Function<ClientGui, List<Column>> builder) {
        this.title = title;
        this.builder = builder;
    }

    public List<Column> build(ClientGui gui) {
        return builder.apply(gui);
    }
}
