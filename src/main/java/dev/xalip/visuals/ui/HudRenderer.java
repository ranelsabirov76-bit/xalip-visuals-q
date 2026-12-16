package dev.xalip.visuals.ui;

import dev.xalip.visuals.XalipVisuals;
import dev.xalip.visuals.module.InfoModule;
import dev.xalip.visuals.module.Module;
import dev.xalip.visuals.module.ModuleManager;
import dev.xalip.visuals.module.Trackers;
import dev.xalip.visuals.module.WaypointsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HudRenderer {
    private static final Map<Module, Float> LIST_ANIM = new HashMap<>();
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static float targetHpAnim = 0f;

    private HudRenderer() {}

    public static void render(GuiGraphicsExtractor g, Minecraft mc) {
        Trackers.frameClicks(mc);
        if (mc.player == null || mc.level == null) return;

        ModuleManager mm = XalipVisuals.modules;

        if (mm.on("atmosphere")) {
            Overlays.atmosphere(g, mm.get("atmosphere").mode());
        }
        if (mm.on("hurtpulse")) Overlays.hurtPulse(g, mc);
        if (mm.on("deathfx")) Overlays.death(g, mc, mc.font);

        Theme t = Theme.current();
        Font f = mc.font;

        int y = 6;
        if (mm.on("hud")) y = watermark(g, f, mc, t, y);
        y = infoPanel(g, f, mc, mm, t, y);
        y = waypointPanel(g, f, mc, mm, t, y);
        effectsPanel(g, f, mc, mm, t, y);

        if (mm.on("targethud")) targetHud(g, f, mc, t);
        if (mm.on("modulelist")) moduleList(g, f, mm, t);
        if (mm.on("armor")) armor(g, f, mc, t);
        if (mm.on("armorwarn")) armorWarning(g, f, mc);
        if (mm.on("keys")) keystrokes(g, f, mc, t);
        if (mm.on("hitmarker")) Overlays.hitMarker(g);
    }

    private static int watermark(GuiGraphicsExtractor g, Font f, Minecraft mc, Theme t, int y) {
        String title = "XALIP VISUALS";
        int fps = mc.getFps();
        String fpsText = fps + " FPS";
        int fpsColor = fps >= 120 ? 0xFF34D399 : fps >= 60 ? 0xFFFBBF24 : 0xFFFB7185;

        String pingText = "";
        var conn = mc.getConnection();
        if (conn != null && mc.player != null) {
            var info = conn.getPlayerInfo(mc.player.getUUID());
            if (info != null) pingText = info.getLatency() + " ms";
        }

        int titleW = f.width(title);
        int fpsW = f.width(fpsText);
        int pingW = pingText.isEmpty() ? 0 : f.width(pingText) + 12;
        int w = 10 + titleW + 12 + fpsW + pingW + 8;

        Draw.panel(g, 6, y, w, 20, t.accent);
        int x = Draw.gradient(g, f, title, 14, y + 6, t, System.currentTimeMillis() / 220.0);

        g.fill(x + 5, y + 4, x + 6, y + 16, 0x33FFFFFF);
        g.text(f, fpsText, x + 10, y + 6, fpsColor, true);

        if (!pingText.isEmpty()) {
            int px = x + 10 + fpsW;
            g.fill(px + 5, y + 4, px + 6, y + 16, 0x33FFFFFF);
            g.text(f, pingText, px + 10, y + 6, Draw.TEXT, true);
        }
        return y + 25;
    }

    private static void targetHud(GuiGraphicsExtractor g, Font f, Minecraft mc, Theme t) {
        LivingEntity target = XalipVisuals.lastTarget;
        if (target == null || !target.isAlive() || System.currentTimeMillis() - XalipVisuals.lastTargetTime > 4000) {
            return;
        }
        float hp = Math.max(0f, target.getHealth());
        float maxHp = Math.max(1f, target.getMaxHealth());
        float frac = Math.min(1f, hp / maxHp);
        targetHpAnim += (frac - targetHpAnim) * 0.18f;

        String name = target.getName().getString();
        String hpText = String.format("%.1f HP", hp);
        int w = Math.max(125, Math.max(f.width(name), f.width(hpText)) + 24);
        int h = 32;
        int x = g.guiWidth() / 2 + 14;
        int y = g.guiHeight() / 2 + 12;

        Draw.panel(g, x, y, w, h, t.accent);
        g.text(f, name, x + 8, y + 5, Draw.TEXT, true);
        g.text(f, hpText, x + w - f.width(hpText) - 8, y + 5, t.accentSoft, true);

        int barX = x + 8;
        int barY = y + 19;
        int barW = w - 16;
        g.fill(barX, barY, barX + barW, barY + 6, 0xFF1E2230);
        int fillW = Math.max(2, Math.round(barW * targetHpAnim));
        int barColor = durabilityColor(targetHpAnim);
        g.fill(barX, barY, barX + fillW, barY + 6, barColor);
    }

    private static int infoPanel(GuiGraphicsExtractor g, Font f, Minecraft mc, ModuleManager mm,
                                 Theme t, int y) {
        List<String[]> rows = new ArrayList<>();
        for (Module m : mm.all()) {
            if (m instanceof InfoModule im && im.enabled()) {
                rows.add(new String[]{im.label(), im.value(mc)});
            }
        }
        if (rows.isEmpty()) return y;
        int labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, f.width(r[0]));
            valueW = Math.max(valueW, f.width(r[1]));
        }
        int w = 10 + labelW + 10 + valueW + 10;
        int h = rows.size() * 12 + 8;
        Draw.panel(g, 6, y, w, h, t.accent);
        int ty = y + 5;
        for (String[] r : rows) {
            g.text(f, r[0], 14, ty, t.accentSoft, true);
            g.text(f, r[1], 14 + labelW + 10, ty, Draw.TEXT, true);
            ty += 12;
        }
        return y + h + 5;
    }

    private static int waypointPanel(GuiGraphicsExtractor g, Font f, Minecraft mc, ModuleManager mm,
                                     Theme t, int y) {
        if (!mm.on("waypoints")) return y;
        WaypointsModule wm = mm.get(WaypointsModule.class);
        String dim = WaypointsModule.dimensionOf(mc);
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float yaw = mc.player.getYRot();

        List<WaypointsModule.Waypoint> near = new ArrayList<>();
        for (WaypointsModule.Waypoint wp : wm.points()) {
            if (wp.dimension().equals(dim)) near.add(wp);
        }
        if (near.isEmpty()) return y;
        near.sort(Comparator.comparingDouble(wp -> dist(wp, px, py, pz)));
        if (near.size() > 5) near = near.subList(0, 5);

        List<String> lines = new ArrayList<>();
        int maxW = f.width("Метки");
        for (WaypointsModule.Waypoint wp : near) {
            double dx = wp.x() - px, dz = wp.z() - pz;
            double target = Math.toDegrees(Math.atan2(-dx, dz));
            double rel = ((target - yaw) % 360 + 540) % 360 - 180;
            int idx = (int) Math.floorMod(Math.round(rel / 45.0), 8L);
            String s = ARROWS[idx] + " " + wp.name() + "  " + (int) dist(wp, px, py, pz) + " м";
            lines.add(s);
            maxW = Math.max(maxW, f.width(s));
        }
        int w = 10 + maxW + 10;
        int h = (lines.size() + 1) * 12 + 8;
        Draw.panel(g, 6, y, w, h, t.accent);
        g.text(f, "Метки", 14, y + 5, t.accentSoft, true);
        int ty = y + 17;
        for (String s : lines) {
            g.text(f, s, 14, ty, Draw.TEXT, true);
            ty += 12;
        }
        return y + h + 5;
    }

    private static double dist(WaypointsModule.Waypoint wp, double x, double y, double z) {
        double dx = wp.x() - x, dy = wp.y() - y, dz = wp.z() - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void effectsPanel(GuiGraphicsExtractor g, Font f, Minecraft mc, ModuleManager mm,
                                     Theme t, int y) {
        if (!mm.on("effects")) return;
        List<String> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int maxW = 0;
        for (MobEffectInstance inst : mc.player.getActiveEffects()) {
            var effect = inst.getEffect().value();
            int lvl = inst.getAmplifier() + 1;
            String level = lvl < ROMAN.length ? ROMAN[lvl] : String.valueOf(lvl);
            String time;
            if (inst.isInfiniteDuration()) {
                time = "∞";
            } else {
                int sec = inst.getDuration() / 20;
                time = (sec / 60) + ":" + String.format("%02d", sec % 60);
            }
            String s = effect.getDisplayName().getString() + " " + level + "  " + time;
            lines.add(s);
            colors.add(effect.isBeneficial() ? 0xFFA7F3D0 : 0xFFFCA5A5);
            maxW = Math.max(maxW, f.width(s));
        }
        if (lines.isEmpty()) return;
        int w = 10 + maxW + 10;
        int h = lines.size() * 12 + 8;
        Draw.panel(g, 6, y, w, h, t.accent);
        int ty = y + 5;
        for (int i = 0; i < lines.size(); i++) {
            g.text(f, lines.get(i), 14, ty, colors.get(i), true);
            ty += 12;
        }
    }

    private static void moduleList(GuiGraphicsExtractor g, Font f, ModuleManager mm, Theme t) {
        List<Module> sorted = new ArrayList<>(mm.all());
        sorted.sort(Comparator.comparingInt((Module m) -> -f.width(m.name())));
        int ry = 6;
        int screenW = g.guiWidth();
        for (Module m : sorted) {
            float a = LIST_ANIM.getOrDefault(m, 0f);
            a += ((m.enabled() ? 1f : 0f) - a) * 0.2f;
            LIST_ANIM.put(m, a);
            if (a < 0.03f) continue;
            int w = f.width(m.name()) + 16;
            int off = (int) ((1f - a) * (w + 10));
            int x = screenW - 6 - w + off;
            g.fill(x, ry, x + w, ry + 15, Draw.BG_INNER);
            g.fill(x + w - 2, ry, x + w, ry + 15, t.accent);
g.text(f, m.name(), x + 7, ry + 4, t.accentSoft, true);
ry += (int) Math.ceil(16 * a);
}
}
private static int durabilityColor(float frac) {
frac = Math.max(0f, Math.min(1f, frac));
int green = 0xFF4ADE80, yellow = 0xFFFACC15, red = 0xFFEF4444;
if (frac >= 0.5f) return Theme.mix(yellow, green, (frac - 0.5f) * 2f);
return Theme.mix(red, yellow, frac * 2f);
}
private static void armor(GuiGraphicsExtractor g, Font f, Minecraft mc, Theme t) {
int x = g.guiWidth() - 62;
int y = g.guiHeight() / 2 - 50;
for (EquipmentSlot slot : ARMOR_SLOTS) {
ItemStack s = mc.player.getItemBySlot(slot);
if (s.isEmpty()) continue;
Draw.panel(g, x, y, 56, 25, t.accent);
g.item(s, x + 6, y + 3);
if (s.isDamageableItem()) {
int max = s.getMaxDamage();
float frac = (max - s.getDamageValue()) / (float) max;
int color = durabilityColor(frac);
int pct = Math.round(frac * 100f);
g.text(f, pct + "%", x + 28, y + 4, color, true);
g.fill(x + 6, y + 20, x + 50, y + 22, 0xFF1F2937);
g.fill(x + 6, y + 20, x + 6 + Math.max(1, Math.round(44 * frac)), y + 22, color);
} else {
g.text(f, "--", x + 28, y + 4, Draw.MUTED, true);
}
y += 28;
}
}
private static void armorWarning(GuiGraphicsExtractor g, Font f, Minecraft mc) {
boolean low = false;
for (EquipmentSlot slot : ARMOR_SLOTS) {
ItemStack s = mc.player.getItemBySlot(slot);
if (s.isEmpty() || !s.isDamageableItem()) continue;
float frac = (s.getMaxDamage() - s.getDamageValue()) / (float) s.getMaxDamage();
if (frac < 0.15f) {
low = true;
break;
}
}
if (!low) return;
double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0);
int a = (int) (140 + 115 * pulse);
String msg = "БРОНЯ ПОЧТИ СЛОМАНА!";
g.text(f, msg, (g.guiWidth() - f.width(msg)) / 2, g.guiHeight() / 2 - 42,
(a << 24) | 0xFF5555, true);
}
private static void keystrokes(GuiGraphicsExtractor g, Font f, Minecraft mc, Theme t) {
int size = 19, gap = 2;
int rowW = size * 3 + gap * 2;
int x0 = g.guiWidth() - 6 - rowW;
int y0 = g.guiHeight() - 6 - (size * 3 + gap * 3 + 22);
key(g, f, x0 + size + gap, y0, size, size, "W", mc.options.keyUp.isDown(), t);
key(g, f, x0, y0 + size + gap, size, size, "A", mc.options.keyLeft.isDown(), t);
key(g, f, x0 + size + gap, y0 + size + gap, size, size, "S", mc.options.keyDown.isDown(), t);
key(g, f, x0 + (size + gap) * 2, y0 + size + gap, size, size, "D", mc.options.keyRight.isDown(), t);
int my = y0 + (size + gap) * 2;
int mw = (rowW - gap) / 2;
mouseKey(g, f, x0, my, mw, "ЛКМ", Trackers.leftCps(), mc.options.keyAttack.isDown(), t);
mouseKey(g, f, x0 + mw + gap, my, mw, "ПКМ", Trackers.rightCps(), mc.options.keyUse.isDown(), t);
int jy = my + 22 + gap;
boolean jump = mc.options.keyJump.isDown();
g.fill(x0, jy, x0 + rowW, jy + 7, jump ? t.accent : Draw.BG_INNER);
}
private static void key(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h,
String label, boolean down, Theme t) {
g.fill(x, y, x + w, y + h, down ? t.accent : Draw.BG_INNER);
g.text(f, label, x + (w - f.width(label)) / 2, y + (h - 8) / 2,
down ? 0xFF101018 : Draw.TEXT, false);
}
private static void mouseKey(GuiGraphicsExtractor g, Font f, int x, int y, int w,
String label, int cps, boolean down, Theme t) {
g.fill(x, y, x + w, y + 22, down ? t.accent : Draw.BG_INNER);
int main = down ? 0xFF101018 : Draw.TEXT;
int sub = down ? 0xFF101018 : Draw.MUTED;
g.text(f, label, x + (w - f.width(label)) / 2, y + 3, main, false);
String c = cps + " CPS";
g.text(f, c, x + (w - f.width(c)) / 2, y + 12, sub, false);
}
}