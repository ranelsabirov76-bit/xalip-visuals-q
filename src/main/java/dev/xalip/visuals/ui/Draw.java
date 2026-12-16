package dev.xalip.visuals.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Modern HUD & GUI drawing helpers with glow borders and gradients. */
public final class Draw {
    public static final int BG = 0xD40D0E15;
    public static final int BG_INNER = 0xE6131520;
    public static final int TEXT = 0xFFF8FAFC;
    public static final int MUTED = 0xFF94A3B8;

    private Draw() {}

    /** Modern layered panel with subtle outer glow, thin border and left accent bar. */
    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int accent) {
        int glow = (accent & 0x00FFFFFF) | 0x26000000;
        int border = (accent & 0x00FFFFFF) | 0x66000000;

        // Soft outer glow
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, glow);
        // Main dark background
        g.fill(x, y, x + w, y + h, BG);
        // Subtle inner highlight
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, BG_INNER);

        // Thin top/bottom/right accent border
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);

        // Bright left accent bar
        g.fill(x, y, x + 2, y + h, accent);
    }

    /** Text whose color waves smoothly between the theme colors. */
    public static int gradient(GuiGraphicsExtractor g, Font font, String s, int x, int y,
                               Theme t, double phase) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            float f = (float) (0.5 + 0.5 * Math.sin(phase + i * 0.42));
            g.text(font, ch, cx, y, Theme.mix(t.accent, t.accentSoft, f), true);
            cx += font.width(ch);
        }
        return cx;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static List<String> wrap(Font font, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.isEmpty() ? word : line + " " + word;
            if (font.width(test) > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    /** Tooltip box with an accent border, kept inside the screen. */
    public static void tooltip(GuiGraphicsExtractor g, Font font, String text, int mx, int my,
                               int screenW, int screenH, int accent) {
        List<String> lines = wrap(font, text, 175);
        int tw = 0;
        for (String l : lines) tw = Math.max(tw, font.width(l));
        int w = tw + 14;
        int h = lines.size() * 11 + 10;
        int x = Math.min(mx + 12, screenW - w - 4);
        int y = Math.min(my + 12, screenH - h - 4);
        x = Math.max(4, x);
        y = Math.max(4, y);
        panel(g, x, y, w, h, accent);
        int ty = y + 5;
        for (String l : lines) {
            g.text(font, l, x + 7, ty, TEXT, false);
            ty += 11;
        }
    }
}
