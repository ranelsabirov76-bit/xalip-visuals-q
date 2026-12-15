package dev.xalip.visuals;

import dev.xalip.visuals.module.Module;
import dev.xalip.visuals.module.ModuleManager;
import dev.xalip.visuals.ui.Theme;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Saves which functions are on, their modes and the theme to config/xalipvisuals.properties. */
public final class Config {
    private Config() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("xalipvisuals.properties");
    }

    public static void load(ModuleManager mm) {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        for (Module m : mm.all()) {
            if (!m.persist()) continue;
            String v = p.getProperty("module." + m.id());
            if (v != null) m.loadEnabled(Boolean.parseBoolean(v));
            String mode = p.getProperty("mode." + m.id());
            if (mode != null) {
                try {
                    m.loadMode(Integer.parseInt(mode));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        Theme.byName(p.getProperty("theme"));
    }

    public static void save(ModuleManager mm) {
        Properties p = new Properties();
        for (Module m : mm.all()) {
            if (!m.persist()) continue;
            p.setProperty("module." + m.id(), String.valueOf(m.enabled()));
            if (m.hasModes()) p.setProperty("mode." + m.id(), String.valueOf(m.mode()));
        }
        p.setProperty("theme", Theme.current().name());
        try (var out = Files.newOutputStream(file())) {
            p.store(out, "Xalip Visuals");
        } catch (IOException ignored) {
        }
    }
}
