package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;

/** Base module. Plain instances act as simple on/off switches that the HUD reads. */
public class Module {
    public enum Category {
        PERFORMANCE("FPS"),
        INFO("Инфо"),
        INTERFACE("Интерфейс"),
        EFFECTS("Эффекты"),
        TOOLS("Утилиты");

        private final String label;
        Category(String label) { this.label = label; }
        public String label() { return label; }
    }

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final String hint;
    private final boolean persist;
    private final String[] modes;
    private boolean enabled;
    private int mode;

    public Module(String id, String name, String description, Category category,
                  String hint, boolean enabledByDefault, boolean persist, String... modes) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.hint = hint;
        this.enabled = enabledByDefault;
        this.persist = persist;
        this.modes = modes;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public Category category() { return category; }
    public String hint() { return hint; }
    public boolean persist() { return persist; }
    public boolean enabled() { return enabled; }

    public boolean hasModes() { return modes.length > 0; }
    public int mode() { return mode; }
    public String modeName() { return modes.length == 0 ? "" : modes[mode]; }

    public void cycleMode() {
        if (modes.length > 0) mode = (mode + 1) % modes.length;
    }

    public void loadMode(int value) {
        if (modes.length > 0 && value >= 0 && value < modes.length) mode = value;
    }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        Minecraft mc = Minecraft.getInstance();
        if (value) onEnable(mc); else onDisable(mc);
    }

    /** Used when loading the config: sets the state without running side effects. */
    public void loadEnabled(boolean value) { this.enabled = value; }

    public void onEnable(Minecraft mc) {}
    public void onDisable(Minecraft mc) {}
    public void tick(Minecraft mc) {}
}
