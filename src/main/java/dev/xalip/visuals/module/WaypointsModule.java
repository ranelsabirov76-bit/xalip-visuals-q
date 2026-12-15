package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Personal waypoints: marks that the player places at their own position
 * (key K). They show on the HUD with distance and direction.
 * This does not track or reveal other players.
 */
public class WaypointsModule extends Module {
    public record Waypoint(String name, String dimension, double x, double y, double z) {}

    private final List<Waypoint> points = new ArrayList<>();
    private int counter = 0;

    public WaypointsModule() {
        super("waypoints", "Метки",
                "Личные метки: нажмите K, чтобы запомнить место. На экране видно расстояние "
                        + "и стрелку направления к метке.",
                Category.TOOLS, "Клавиша: K", true, true);
    }

    public List<Waypoint> points() { return points; }

    public static String dimensionOf(Minecraft mc) {
        return mc.level == null ? "" : mc.level.dimension().toString();
    }

    public void addHere(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        Vec3 p = mc.player.position();
        counter++;
        points.add(new Waypoint("Метка " + counter, dimensionOf(mc), p.x, p.y, p.z));
    }

    public void remove(int index) {
        if (index >= 0 && index < points.size()) points.remove(index);
    }
}
