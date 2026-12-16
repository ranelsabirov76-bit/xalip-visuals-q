package dev.xalip.visuals.ui;

import dev.xalip.visuals.Config;
import dev.xalip.visuals.XalipVisuals;
import dev.xalip.visuals.module.Module;
import dev.xalip.visuals.module.WaypointsModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Animated menu. Click a card to toggle a function, hover it to read what it does.
 * Tabs group the functions, the chip in the header switches the color theme.
 */
public class ClickGuiScreen extends Screen {
    private static final int PW = 300;
    private static final int CH = 26;
    private static final int GAP = 2;
    private static final int TOP = 16;
    private static final int MAX_ROWS = 4;

    private static int tab = 0;

    private final Map<Module, Float> anim = new HashMap<>();
    private long opened;

    public ClickGuiScreen() {
        super(Component.literal("Xalip Visuals"));
    }

    @Override
    protected void init() {
        opened = System.currentTimeMillis();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        Config.save(XalipVisuals.modules);
    }

    private int px() { return (width - PW) / 2; }

    private int tabsY() { return TOP + 34; }

    private int listTop() { return tabsY() + 24; }

    private List<Module> tabModules() {
        Module.Category c = Module.Category.values()[tab];
        return XalipVisuals.modules.all().stream().filter(m -> m.category() == c).toList();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        Theme t = Theme.current();
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 200f);
        float ease = 1f - (1f - open) * (1f - open);
        int slide = (int) ((1f - ease) * 16);
        int x = px();
        int y = TOP + slide;
        String tip = null;

        // Header
        Draw.panel(g, x, y, PW, 30, t.accent);
        Draw.gradient(g, font, "Xalip Visuals", x + 10, y + 6, t, System.currentTimeMillis() / 250.0);
        g.text(font, "Наведите на функцию, чтобы узнать, что она делает", x + 10, y + 18, Draw.MUTED, false);
        String chip = t.label;
        int cw = font.width(chip) + 14;
        int cx = x + PW - cw - 8;
        int cy = y + 7;
        boolean chipHover = Draw.inside(mx, my, cx, cy, cw, 16);
        g.fill(cx, cy, cx + cw, cy + 16, chipHover ? t.accentSoft : t.accent);
        g.text(font, chip, cx + 7, cy + 4, 0xFF101018, false);
        if (chipHover) tip = "Нажмите, чтобы сменить цветовую тему меню и HUD.";

        // Tabs
        Module.Category[] cats = Module.Category.values();
        int tw = PW / cats.length;
        int ty = tabsY() + slide;
        g.fill(x, ty, x + PW, ty + 18, 0xB0101018);
        for (int i = 0; i < cats.length; i++) {
            boolean sel = i == tab;
            boolean hover = Draw.inside(mx, my, x + i * tw, tabsY(), tw, 18);
            String label = cats[i].label();
            int color = sel ? t.accentSoft : hover ? Draw.TEXT : Draw.MUTED;
            g.text(font, label, x + i * tw + (tw - font.width(label)) / 2, ty + 5, color, false);
            if (sel) g.fill(x + i * tw + 8, ty + 16, x + (i + 1) * tw - 8, ty + 18, t.accent);
        }

        // Cards
        List<Module> mods = tabModules();
        int cardY = listTop() + slide;
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            float a = anim.getOrDefault(m, m.enabled() ? 1f : 0f);
            a += ((m.enabled() ? 1f : 0f) - a) * 0.25f;
            anim.put(m, a);

            int yy = cardY + i * (CH + GAP);
            boolean hover = Draw.inside(mx, my, x, listTop() + i * (CH + GAP), PW, CH);
            int base = hover ? 0xE0181826 : 0xC0101018;
            g.fill(x, yy, x + PW, yy + CH, base);
            g.fill(x, yy, x + 3, yy + CH, Theme.mix(0xFF3F3F55, t.accent, a));
            g.text(font, m.name(), x + 12, yy + 5, Draw.TEXT, true);
            String sub;
            if (m.hasModes()) sub = "Режим: " + m.modeName() + "  (ПКМ: сменить)";
            else if (!m.hint().isEmpty()) sub = m.hint();
            else sub = m.enabled() ? "Включено" : "Выключено";
            g.text(font, sub, x + 12, yy + 15, Draw.MUTED, false);

            int sx = x + PW - 36;
            int sy = yy + 7;
            g.fill(sx, sy, sx + 24, sy + 12, Theme.mix(0xFF2A2A3A, t.accent, a));
            int knob = sx + 2 + (int) (a * 12);
            g.fill(knob, sy + 2, knob + 8, sy + 10, 0xFFFFFFFF);

            if (hover) tip = m.description();
        }

        // Waypoint list (only on the tools tab)
        WaypointsModule wm = XalipVisuals.modules.get(WaypointsModule.class);
        if (cats[tab] == Module.Category.TOOLS && !wm.points().isEmpty()) {
            int wy0 = listTop() + mods.size() * (CH + GAP) + 4;
            g.text(font, "Ваши метки", x, wy0 + slide, t.accentSoft, true);
            int shown = Math.min(MAX_ROWS, wm.points().size());
            for (int i = 0; i < shown; i++) {
                WaypointsModule.Waypoint wp = wm.points().get(i);
                int ry = wy0 + 12 + i * 16;
                String s = String.format("%s   %.0f  %.0f  %.0f", wp.name(), wp.x(), wp.y(), wp.z());
                boolean hover = Draw.inside(mx, my, x, ry, PW, 14);
                g.fill(x, ry + slide, x + PW, ry + 14 + slide, hover ? 0xE0301820 : 0xC0101018);
                g.text(font, s, x + 8, ry + 3 + slide, Draw.TEXT, false);
                g.text(font, "×", x + PW - 12, ry + 3 + slide, 0xFFFCA5A5, false);
                if (hover) tip = "Нажмите, чтобы удалить эту метку.";
            }
            if (wm.points().size() > shown) {
                g.text(font, "и ещё " + (wm.points().size() - shown) + "...", x, wy0 + 12 + shown * 16 + slide,
                        Draw.MUTED, false);
            }
        }

             String footer = "Right Shift: меню    C: зум    K: сохранить метку";
        g.text(font, footer, (width - font.width(footer)) / 2, height - 14, 0xFF6B7280, false);

        if (tip != null) Draw.tooltip(g, font, tip, mx, my, width, height, t.accent);

                boolean up = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_UP);
        boolean down = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN);
        boolean left = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LEFT);
        boolean right = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
        boolean enter = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN);
        boolean space = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_SPACE);
        boolean tKey = com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_T);

        Module.Category[] cats = Module.Category.values();
        if (left && !wasLeftKey) { tab = (tab - 1 + cats.length) % cats.length; selIdx = 0; }
        if (right && !wasRightKey) { tab = (tab + 1) % cats.length; selIdx = 0; }
        if (tKey && !wasTKey) Theme.next();

        List<Module> list = tabModules();
        if (!list.isEmpty()) {
            if (up && !wasUpKey) selIdx = (selIdx - 1 + list.size()) % list.size();
            if (down && !wasDownKey) selIdx = (selIdx + 1) % list.size();
            if (selIdx >= list.size()) selIdx = 0;
            int sy = listTop() + slide + selIdx * (CH + GAP);
            g.fill(px(), sy, px() + PW, sy + 1, t.accentSoft);
            g.fill(px(), sy + CH - 1, px() + PW, sy + CH, t.accentSoft);
            if (enter && !wasEnterKey) list.get(selIdx).toggle();
            if (space && !wasSpaceKey && list.get(selIdx).hasModes()) list.get(selIdx).cycleMode();
        }
        wasUpKey = up; wasDownKey = down; wasLeftKey = left; wasRightKey = right; wasEnterKey = enter; wasSpaceKey = space; wasTKey = tKey;
    }

    private static int selIdx = 0;
    private boolean wasUpKey, wasDownKey, wasLeftKey, wasRightKey, wasEnterKey, wasSpaceKey, wasTKey;



    private boolean handleClick(double mx, double my, int button) {
        int x = px();
        Theme t = Theme.current();

        // Правый клик (ПКМ) по карточке переключает режим модуля
        if (button == 1) {
            List<Module> list = tabModules();
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).hasModes()
                        && Draw.inside(mx, my, x, listTop() + i * (CH + GAP), PW, CH)) {
                    list.get(i).cycleMode();
                    return true;
                }
            }
            return false;
        }
        if (button != 0) return false;

        // Переключение цветовой темы (кнопка в шапке справа)
        int cw = font.width(t.label) + 14;
        if (Draw.inside(mx, my, x + PW - cw - 8, TOP + 7, cw, 16)) {
            Theme.next();
            return true;
        }

        // Переключение вкладок категорий
        Module.Category[] cats = Module.Category.values();
        int tw = PW / cats.length;
        for (int i = 0; i < cats.length; i++) {
            if (Draw.inside(mx, my, x + i * tw, tabsY(), tw, 18)) {
                tab = i;
                return true;
            }
        }

        // Включение/выключение модулей
        List<Module> mods = tabModules();
        for (int i = 0; i < mods.size(); i++) {
            if (Draw.inside(mx, my, x, listTop() + i * (CH + GAP), PW, CH)) {
                mods.get(i).toggle();
                return true;
            }
        }

        // Удаление меток (Waypoints)
        WaypointsModule wm = XalipVisuals.modules.get(WaypointsModule.class);
        if (cats[tab] == Module.Category.TOOLS) {
            int wy0 = listTop() + mods.size() * (CH + GAP) + 4;
            int shown = Math.min(MAX_ROWS, wm.points().size());
            for (int i = 0; i < shown; i++) {
                if (Draw.inside(mx, my, x, wy0 + 12 + i * 16, PW, 14)) {
                    wm.remove(i);
                    return true;
                }
            }
        }
        return false;
    }
}

