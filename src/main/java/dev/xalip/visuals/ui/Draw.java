package dev.xalip.visuals.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Small drawing helpers shared by the HUD and the menu. */
public final class Draw {
    public static final int BG = 0xC0101018;
    public static final int TEXT = 0xFFF3F4F6;
    public static final int MUTED = 0xFF9CA3AF;

    private Draw() {}

    /** Dark panel with softly cut corners, a faint shadow and an accent bar on the left. */
    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int accent) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x30000000);
        g.fill(x + 1, y, x + w - 1, y + h, BG);
        g.fill(x, y + 1, x + w, y + h - 1, BG);
        g.fill(x, y + 2, x + 2, y + h - 2, accent);
    }

    /** Text whose color waves between the theme colors. Returns the x after the text. */
    public static int gradient(GuiGraphicsExtractor g, Font font, String s, int x, int y,
                               Theme t, double phase) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            float f = (float) (0.5 + 0.5 * Math.sin(phase + i * 0.45));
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
        List<String> lines = wrap(font, text, 170);
        int tw = 0;
        for (String l : lines) tw = Math.max(tw, font.width(l));
        int w = tw + 12;
        int h = lines.size() * 11 + 8;
        int x = Math.min(mx + 12, screenW - w - 4);
        int y = Math.min(my + 12, screenH - h - 4);
        x = Math.max(4, x);
        y = Math.max(4, y);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, accent);
        g.fill(x, y, x + w, y + h, 0xF0101018);
        int ty = y + 5;
        for (String l : lines) {
            g.text(font, l, x + 6, ty, TEXT, false);
            ty += 11;
        }
    }
}
