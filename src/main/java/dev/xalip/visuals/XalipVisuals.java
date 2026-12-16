package dev.xalip.visuals;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class XalipVisuals implements ClientModInitializer {
    public static final String ID = "xalipvisuals";
    public static ModuleManager modules;

    public static LivingEntity lastTarget;
    public static long lastTargetTime;

    private static final String[] DIRS = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static KeyMapping openGui;
    private static KeyMapping zoomKey;
    private static KeyMapping addWaypoint;
    private static boolean rshiftWasDown = false;
    private static Method cachedSetScreen = null;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();

        modules.register(new FpsBoostModule());

        modules.register(new Module("fullbright", "Яркость (Fullbright)",
                "Даёт максимальную яркость в темноте и пещерах без мерцания.",
                Category.PERFORMANCE, "", true, true) {
            @Override
            public void tick(Minecraft mc) {
                if (enabled() && mc.player != null) {
                    mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
                }
            }

            @Override
            public void onDisable(Minecraft mc) {
                if (mc.player != null) {
                    mc.player.removeEffect(MobEffects.NIGHT_VISION);
                }
            }
        });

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
                "Показывает задержку до сервера в миллисекундах.", "Пинг",
                mc -> {
                    var conn = mc.getConnection();
                    if (conn == null) return "--";
                    var info = conn.getPlayerInfo(mc.player.getUUID());
                    return info == null ? "--" : info.getLatency() + " мс";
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
                "Показывает количество тотемов, золотых яблок и эндер-жемчуга в инвентаре.",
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
                "Показывает количество кликов в секунду (ЛКМ | ПКМ).", "CPS",
                mc -> Trackers.leftCps() + " | " + Trackers.rightCps()));
        modules.register(new Module("hud", "Ватермарка",
                "Стильная ватермарка Xalip Visuals со счётчиком FPS.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("targethud", "Target HUD",
                "Карточка цели при ударе по игроку или мобу (имя и полоска HP).",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("modulelist", "Список функций",
                "Список включённых функций в правом верхнем углу с плавной анимацией.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("armor", "Броня",
                "Показывает вашу броню и процент оставшейся прочности.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("effects", "Эффекты",
                "Показывает активные эффекты зелий и таймер.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("keys", "Клавиши",
                "Показывает нажатые клавиши W A S D, пробел и кнопки мыши с CPS.",
                Category.INTERFACE, "", true, true));
        modules.register(new Module("armorwarn", "Предупреждение о броне",
                "Мигающая надпись, когда броня почти сломана (<15%).",
                Category.INTERFACE, "", true, true));

        modules.register(new Module("swinganim", "Swing Animation",
                "Визуальный стиль взмаха руки. Режим переключается ПКМ в меню.",
                Category.EFFECTS, "", true, true, "1.7 Старая", "Плавная", "Удар", "Вращение") {
            @Override
            public void tick(Minecraft mc) {
                if (enabled() && mc.player != null && mc.options.keyAttack.isDown()) {
                    try {
                        var m = mc.player.getClass().getMethod("swing", InteractionHand.class);
                        m.invoke(mc.player, InteractionHand.MAIN_HAND);
                    } catch (Throwable ignored) {}
                }
            }
        });
        modules.register(new Module("trails", "Шлейф (Trails)",
                "Красивый след из частиц за вами при беге и прыжках. Режим меняется ПКМ.",
                Category.EFFECTS, "", true, true, "Искры", "Сердца", "Огонь", "Магия") {
            @Override
            public void tick(Minecraft mc) {
                if (!enabled() || mc.player == null || mc.level == null) return;
                if (Trackers.speed() > 1.5) {
                    var p = switch (mode()) {
                        case 1 -> ParticleTypes.HEART;
                        case 2 -> ParticleTypes.FLAME;
                        case 3 -> ParticleTypes.ENCHANT;
                        default -> ParticleTypes.END_ROD;
                    };
                    mc.level.addParticle(p,
                            mc.player.getX() + (Math.random() - 0.5) * 0.3,
                            mc.player.getY() + 0.15,
                            mc.player.getZ() + (Math.random() - 0.5) * 0.3,
                            0, 0.02, 0);
                }
            }
        });
        modules.register(new Module("atmosphere", "Атмосфера",
                "Накладывает на экран цветовую дымку (Закат, Ночь, Туман, Неон). Меняется ПКМ.",
                Category.EFFECTS, "", false, true, "Закат", "Ночь", "Туман", "Неон"));
        modules.register(new Module("deathfx", "Анимация смерти",
                "Красивая анимация при смерти.",
                Category.EFFECTS, "", true, true));
        modules.register(new Module("hurtpulse", "Пульс при низком HP",
                "Красная пульсация по краям экрана при низком здоровье.",
                Category.EFFECTS, "", true, true));
        modules.register(new Module("hitfx", "Частицы удара",
                "Красивые частицы при ударе по цели. Меняется ПКМ.",
                Category.EFFECTS, "", true, true, "Искры", "Магия", "Сердца", "Огонь"));
        modules.register(new Module("hitsound", "Звук удара",
                "Дополнительный звук при ударе. Меняется ПКМ.",
                Category.EFFECTS, "", false, true, "Динь", "Хрусталь", "Стрела", "Победа"));
        modules.register(new Module("hitmarker", "Хитмаркер",
                "Крестик на прицеле вспыхивает при попадании по цели.",
                Category.EFFECTS, "", true, true));

        modules.register(new Module("autosprint", "Авто-спринт",
                "Автоматически включает бег при движении вперёд.",
                Category.TOOLS, "", true, true) {
            @Override
            public void tick(Minecraft mc) {
                if (enabled() && mc.player != null && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
                    mc.player.setSprinting(true);
                }
            }
        });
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
            boolean shouldOpen = false;
            while (openGui.consumeClick()) {
                shouldOpen = true;
            }
            try {
                boolean down = InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
                if (down && !rshiftWasDown) shouldOpen = true;
                rshiftWasDown = down;
            } catch (Throwable ignored) {}

            if (shouldOpen) {
                openClickGui(mc);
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
            if (player == mc.player) {
                HitEffects.onAttack(mc, entity);
                if (entity instanceof LivingEntity le) {
                    lastTarget = le;
                    lastTargetTime = System.currentTimeMillis();
                }
            }
            return InteractionResult.PASS;
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(ID, "hud"),
                (graphics, tickCounter) -> HudRenderer.render(graphics, Minecraft.getInstance()));
    }

        private static void openClickGui(Minecraft mc) {
        try {
            if (cachedSetScreen == null) {
                for (Method m : Minecraft.class.getMethods()) {
                    if (m.getParameterCount() == 1 && Screen.class.isAssignableFrom(m.getParameterTypes()[0])) {
                        String n = m.getName().toLowerCase();
                        if (!n.contains("disconnect") && !n.contains("clear") && !n.contains("level") && !n.contains("world")) {
                            cachedSetScreen = m;
                            break;
                        }
                    }
                }
            }
            if (cachedSetScreen != null) {
                cachedSetScreen.invoke(mc, new ClickGuiScreen());
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }
}
