package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;

/** Hold the zoom key to narrow the field of view; releasing restores it. */
public class ZoomModule extends Module {
    private static final int ZOOM_FOV = 28;
    private boolean held;
    private boolean zooming;
    private Integer prevFov;

    public ZoomModule() {
        super("zoom", "Зум",
                "Приближает картинку, пока вы держите клавишу C. Отпустите, и всё вернётся.",
                Category.TOOLS, "Клавиша: C", true, true);
    }

    public void setHeld(boolean value) { this.held = value; }

    @Override
    public void tick(Minecraft mc) {
        if (held && !zooming) {
            prevFov = mc.options.fov().get();
            mc.options.fov().set(ZOOM_FOV);
            zooming = true;
        } else if (!held && zooming) {
            restore(mc);
        }
    }

    @Override
    public void onDisable(Minecraft mc) {
        restore(mc);
    }

    /** Also called when the game closes so the FOV is never saved zoomed. */
    public void restore(Minecraft mc) {
        if (zooming && prevFov != null) mc.options.fov().set(prevFov);
        zooming = false;
        prevFov = null;
    }
}
