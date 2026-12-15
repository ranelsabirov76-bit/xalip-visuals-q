package dev.xalip.visuals.ui;

/** Color themes for the HUD and menu. Colors are ARGB. */
public enum Theme {
    VIOLET("Фиолетовая", 0xFF8B5CF6, 0xFFC4B5FD),
    OCEAN("Океан", 0xFF22D3EE, 0xFFA5F3FC),
    SUNSET("Закат", 0xFFFB7185, 0xFFFDBA74),
    MINT("Мята", 0xFF34D399, 0xFFA7F3D0),
    GOLD("Золото", 0xFFFBBF24, 0xFFFDE68A);

    public final String label;
    public final int accent;
    public final int accentSoft;

    Theme(String label, int accent, int accentSoft) {
        this.label = label;
        this.accent = accent;
        this.accentSoft = accentSoft;
    }

    private static Theme current = VIOLET;

    public static Theme current() { return current; }

    public static void next() {
        current = values()[(current.ordinal() + 1) % values().length];
    }

    public static void byName(String name) {
        if (name == null) return;
        try {
            current = valueOf(name);
        } catch (IllegalArgumentException ignored) {
        }
    }

    /** Linear blend between two ARGB colors, t in [0,1]. */
    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (int) (((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        int ar = (int) (((a >>> 16) & 255) * (1 - t) + ((b >>> 16) & 255) * t);
        int ag = (int) (((a >>> 8) & 255) * (1 - t) + ((b >>> 8) & 255) * t);
        int ab = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (aa << 24) | (ar << 16) | (ag << 8) | ab;
    }
}
