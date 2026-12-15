package dev.xalip.visuals.ui;

import dev.xalip.visuals.fx.HitEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Full-screen visual effects: atmosphere tint, vignettes, death animation, hit marker. */
public final class Overlays {
    // top RGB, bottom RGB, top alpha, bottom alpha
    private static final int[][] ATMO = {
            {0xFF8A3D, 0xE0457B, 0x38, 0x26}, // Закат
            {0x0B1E6B, 0x050518, 0x48, 0x30}, // Ночь
            {0xCFD8DC, 0xECEFF1, 0x28, 0x40}, // Туман
            {0x7C3AED, 0x06B6D4, 0x34, 0x2C}  // Неон
    };

    private static boolean wasDead;
    private static long deathStart;

    private Overlays() {}

    /** Soft colored haze that fades from the top of the screen to the bottom, plus a light vignette. */
    public static void atmosphere(GuiGraphicsExtractor g, int mode) {
        int[] c = ATMO[Math.floorMod(mode, ATMO.length)];
        int w = g.guiWidth(), h = g.guiHeight();
        int bands = 24;
        double pulse = 0.88 + 0.12 * Math.sin(System.currentTimeMillis() / 1800.0);
        for (int i = 0; i < bands; i++) {
            float f = i / (bands - 1f);
            int rgb = Theme.mix(0xFF000000 | c[0], 0xFF000000 | c[1], f) & 0xFFFFFF;
            int a = (int) ((c[2] + (c[3] - c[2]) * f) * pulse);
            g.fill(0, h * i / bands, w, h * (i + 1) / bands, (a << 24) | rgb);
        }
        vignette(g, 0x000000, 0.5f);
    }

    /** Darkened screen edges. strength is roughly 0..1. */
    public static void vignette(GuiGraphicsExtractor g, int rgb, float strength) {
        int w = g.guiWidth(), h = g.guiHeight();
        int steps = 10, th = 5;
        for (int k = 0; k < steps; k++) {
            float fall = 1f - k / (float) steps;
            int a = (int) (strength * 0xA0 * fall * fall);
            if (a <= 0) continue;
            a = Math.min(a, 255);
            int color = (a << 24) | rgb;
            g.fill(0, k * th, w, k * th + th, color);
            g.fill(0, h - k * th - th, w, h - k * th, color);
            g.fill(k * th, 0, k * th + th, h, color);
            g.fill(w - k * th - th, 0, w - k * th, h, color);
        }
    }

    /** Red pulsing edges when health is low. */
    public static void hurtPulse(GuiGraphicsExtractor g, Minecraft mc) {
        float hp = mc.player.getHealth();
        if (hp > 6f || hp <= 0f) return;
        float low = 1f - hp / 6f;
        double speed = 0.006 + 0.008 * low;
        float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() * speed));
        vignette(g, 0xB00000, 0.35f + 0.65f * low * pulse);
    }

    /** Flash, red fade and a title when the player dies. */
    public static void death(GuiGraphicsExtractor g, Minecraft mc, Font font) {
        boolean dead = mc.player.getHealth() <= 0f;
        if (!dead) {
            wasDead = false;
            return;
        }
        long now = System.currentTimeMillis();
        if (!wasDead) {
            wasDead = true;
            deathStart = now;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        float t = Math.min(1f, (now - deathStart) / 1800f);

        g.fill(0, 0, w, h, ((int) (0x70 * t) << 24) | 0x7A0000);
        vignette(g, 0x400000, 0.4f + 0.6f * t);

        float flash = 1f - Math.min(1f, (now - deathStart) / 250f);
        if (flash > 0f) g.fill(0, 0, w, h, ((int) (0xC0 * flash) << 24) | 0xFFFFFF);

        String s = "ВЫ ПОГИБЛИ";
        int a = (int) (255 * Math.min(1f, Math.max(0f, (t - 0.3f) / 0.5f)));
        if (a > 8) g.text(font, s, (w - font.width(s)) / 2, h / 3, (a << 24) | 0xFF5555, true);
    }

    /** Small X on the crosshair that flashes after a hit. */
    public static void hitMarker(GuiGraphicsExtractor g) {
        long dt = System.currentTimeMillis() - HitEffects.lastHit();
        if (dt < 0 || dt > 260) return;
        int a = (int) (255 * (1f - dt / 260f));
        int color = (a << 24) | 0xFFFFFF;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        for (int k = 3; k <= 8; k++) {
            g.fill(cx - k, cy - k, cx - k + 2, cy - k + 2, color);
            g.fill(cx + k - 1, cy - k, cx + k + 1, cy - k + 2, color);
            g.fill(cx - k, cy + k - 1, cx - k + 2, cy + k + 1, color);
            g.fill(cx + k - 1, cy + k - 1, cx + k + 1, cy + k + 1, color);
        }
    }
}
