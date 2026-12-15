package dev.xalip.visuals.module;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/** Shared measurements used by HUD info lines (CPS, speed). */
public final class Trackers {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
    private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
    private static boolean lastLeft, lastRight;

    private static double lastX, lastZ, speed;
    private static boolean hasPos;

    private Trackers() {}

    /** Called every rendered frame so fast clicking is counted properly. */
    public static void frameClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown();
        boolean r = mc.options.keyUse.isDown();
        if (l && !lastLeft) LEFT.add(now);
        if (r && !lastRight) RIGHT.add(now);
        lastLeft = l;
        lastRight = r;
        trim(LEFT, now);
        trim(RIGHT, now);
    }

    /** Called every client tick. */
    public static void tickSpeed(Minecraft mc) {
        if (mc.player == null) {
            hasPos = false;
            speed = 0;
            return;
        }
        double x = mc.player.getX();
        double z = mc.player.getZ();
        if (hasPos) {
            double now = Math.hypot(x - lastX, z - lastZ) * 20.0;
            speed = speed * 0.6 + now * 0.4;
        }
        lastX = x;
        lastZ = z;
        hasPos = true;
    }

    private static void trim(ArrayDeque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
    }

    public static int leftCps() { return LEFT.size(); }
    public static int rightCps() { return RIGHT.size(); }
    public static double speed() { return speed; }
}
