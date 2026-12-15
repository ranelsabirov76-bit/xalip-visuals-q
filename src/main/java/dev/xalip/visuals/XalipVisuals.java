package dev.xalip.visuals;

import dev.xalip.visuals.fx.HitEffects;
import dev.xalip.visuals.module.FpsBoostModule;
import dev.xalip.visuals.module.InfoModule;
import dev.xalip.visuals.module.Module;
import dev.xalip.visuals.module.Module.Category;
import dev.xalip.visuals.module.ModuleManager;
import dev.xalip.visuals.module.Trackers;
import dev.xalip.visuals.module.WaypointsModule;
import dev.xalip.visuals.module.ZoomModule;
import dev.xalip.visuals.ui.ClickGuiScreen;
import dev.xalip.visuals.ui.HudRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.platform.InputConstants;


import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Xalip Visuals: client-only quality-of-life mod.
 * Contains no combat or player-targeting features by design.
 */
public class XalipVisuals implements ClientModInitializer {
    public static final String ID = "xalipvisuals";
    public static ModuleManager modules;

    private static final String[] DIRS = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static KeyMapping openGui;
    private static KeyMapping zoomKey;
    private static KeyMapping addWaypoint;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();

        modules.register(new FpsBoostModule());

        modules.register(new InfoModule("coords", "Координаты",
                "Показывает ваши координаты X, Y, Z на экране.", "XYZ",
                mc -> String.format(Locale.ROOT, "%.1f  %.1f  %.1f",
                        mc.player.getX(), mc.player.getY(), mc.player.getZ())));
        modules.register(new InfoModule("direction", "Направление",
                "Показывает, в какую сторону света вы смотрите (С, Ю, З, В) и угол поворота.", "Взгляд",
                mc -> {
                    float yaw = ((mc.player.getYRot() % 360f) + 360f) % 360f;
                    int idx = Math.round(yaw / 45f) % 8;
                    return DIRS[idx] + "  " + Math.round(yaw) + "°";
                }));
        modules.register(new InfoModule("ping", "Пинг",
                "Показывает задержку до сервера в миллисекундах. Чем меньше, тем лучше.", "Пинг",
                mc -> {
                    var conn = mc.getConnection();
                    if (conn == null) return "—";
                    var info = conn.getPlayerInfo(mc.player.getUUID());
                    return info == null ? "—" : info.getLatency() + " мс";
                }));
        modules.register(new InfoModule("speed", "Скорость",
                "Показывает вашу скорость передвижения в блоках в секунду.", "Скорость",
                mc -> String.format(Locale.ROOT, "%.1f бл/с", Trackers.speed())));
        modules.register(new InfoModule("clock", "Часы",
                "Показывает реальное время на вашем компьютере.", "Время",
                mc -> LocalTime.now().format(CLOCK)));
        modules.register(new InfoModule("memory", "Память",
                "Показывает, сколько оперативной памяти использует игра.", "ОЗУ",
                mc -> {
                    Runtime rt = Runtime.getRuntime();
                    long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
                    long max = rt.maxMemory() / 1048576L;
                    return used + " / " + max + " МБ";
                }));
        modules.register(new InfoModule("supplies", "Запасы",
                "Показывает, сколько у вас в инвентаре тотемов бессмертия, золотых яблок и жемчуга Края.",
                "Запасы", mc -> {
                    int totems = 0, apples = 0, pearls = 0;
                    var inv = mc.player.getInventory();
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        var s = inv.getItem(i);
                        if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
                        else if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) apples += s.getCount();
                        else if (s.is(Items.ENDER_PEARL)) pearls += s.getCount();
                    }
                    return "тотемы " + totems + " | яблоки " + apples + " | жемчуг " + pearls;
                }));
        modules.register(new InfoModule("cps", "CPS",
                "Показывает, сколько раз в секунду вы нажимаете левую и правую кнопки мыши.", "CPS",
                mc -> Trackers.leftCps() + " | " + Trackers.rightCps()));

        modules.register(new Module("hud", "Ватермарка",
                "Красивая ватермарка с названием клиента и счётчиком FPS в левом верхнем углу.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("modulelist", "Список функций",
                "Список включённых функций в правом верхнем углу с плавной анимацией.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("armor", "Броня",
                "Показывает вашу броню и сколько прочности у неё осталось в процентах.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("effects", "Эффекты",
                "Показывает действующие эффекты зелий и сколько они ещё продлятся.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("keys", "Клавиши",
                "Показывает нажатые клавиши W A S D, пробел и кнопки мыши с их CPS в правом нижнем углу.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("armorwarn", "Предупреждение о броне",
                "Мигающая надпись в центре экрана, когда любая часть брони почти сломана (меньше 15%).",
                Category.INTERFACE, "", true, true));

        modules.register(new Module("atmosphere", "Атмосфера",
                "Накладывает на экран красивую цветовую дымку: закат, ночь, туман или неон. "
                        + "Это оформление экрана, само небо в игре не меняется.",
                Category.EFFECTS, "", false, true, "Закат", "Ночь", "Туман", "Неон"));
        modules.register(new Module("deathfx", "Анимация смерти",
                "Красивая анимация при смерти: вспышка, красное затемнение и надпись «ВЫ ПОГИБЛИ».",
                Category.EFFECTS, "", true, true));
        modules.register(new Module("hurtpulse", "Пульс при низком HP",
                "Когда у вас осталось мало здоровья, края экрана пульсируют красным.",
                Category.EFFECTS, "", true, true));
        modules.register(new Module("hitfx", "Частицы удара",
                "Красивые частицы в месте удара по цели. Режим меняется правой кнопкой мыши.",
                Category.EFFECTS, "", true, true, "Искры", "Магия", "Сердца", "Огонь"));
        modules.register(new Module("hitsound", "Звук удара",
                "Приятный дополнительный звук при ударе. Режим меняется правой кнопкой мыши.",
                Category.EFFECTS, "", false, true, "Динь", "Хрусталь", "Стрела", "Победа"));
        modules.register(new Module("hitmarker", "Хитмаркер",
                "Маленький крестик на прицеле коротко вспыхивает, когда вы попали по цели.",
                Category.EFFECTS, "", true, true));

        modules.register(new ZoomModule());
        modules.register(new WaypointsModule());

        Config.load(modules);

                KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));

    openGui = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xalipvisuals.gui", InputConstants.KEY_RSHIFT, cat));
        zoomKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xalipvisuals.zoom", InputConstants.KEY_C, cat));
        addWaypoint = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xalipvisuals.waypoint", InputConstants.KEY_K, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openGui.consumeClick()) {
                mc.schedule(() -> {
                    try {
                        Minecraft.class.getMethod("setScreen", net.minecraft.client.gui.screens.Screen.class)
                                .invoke(mc, new ClickGuiScreen());
                    } catch (Exception ignored) {}
                });
            }
            while (addWaypoint.consumeClick()) {
                WaypointsModule wm = modules.get(WaypointsModule.class);
                if (wm.enabled()) wm.addHere(mc);
            }
            modules.get(ZoomModule.class).setHeld(zoomKey.isDown());
            Trackers.tickSpeed(mc);
            modules.tick(mc);
        });


        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            modules.get(FpsBoostModule.class).restore(mc);
            modules.get(ZoomModule.class).restore(mc);
            Config.save(modules);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            Minecraft mc = Minecraft.getInstance();
            if (player == mc.player) HitEffects.onAttack(mc, entity);
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(ID, "hud"),
                (graphics, tickCounter) -> HudRenderer.render(graphics, Minecraft.getInstance()));
    }
}
