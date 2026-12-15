package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;

import java.util.function.Function;

/** A module that contributes one "label: value" line to the HUD info panel. */
public class InfoModule extends Module {
    private final String label;
    private final Function<Minecraft, String> value;

    public InfoModule(String id, String name, String description, String label,
                      Function<Minecraft, String> value) {
        super(id, name, description, Category.INFO, "", true, true);
        this.label = label;
        this.value = value;
    }

    public String label() { return label; }

    public String value(Minecraft mc) {
        try {
            return value.apply(mc);
        } catch (RuntimeException e) {
            return "—";
        }
    }
}
