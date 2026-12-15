package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {
    private final List<Module> all = new ArrayList<>();

    public void register(Module m) { all.add(m); }

    public List<Module> all() { return all; }

    public boolean on(String id) {
        for (Module m : all) {
            if (m.id().equals(id)) return m.enabled();
        }
        return false;
    }

    public Module get(String id) {
        for (Module m : all) {
            if (m.id().equals(id)) return m;
        }
        throw new IllegalStateException("Module not registered: " + id);
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> type) {
        for (Module m : all) {
            if (type.isInstance(m)) return (T) m;
        }
        throw new IllegalStateException("Module not registered: " + type.getSimpleName());
    }

    public void tick(Minecraft mc) {
        for (Module m : all) {
            if (m.enabled()) m.tick(mc);
        }
    }
}
