package dev.xalip.visuals.module;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/**
 * Applies lightweight video settings for higher FPS and restores the
 * player's original values when disabled or when the game closes.
 */
public class FpsBoostModule extends Module {
    private Integer prevRender, prevSim, prevMaxFps, prevBlend;
    private Double prevEntityScale;
    private CloudStatus prevClouds;
    private ParticleStatus prevParticles;
    private Boolean prevEntityShadows;

    public FpsBoostModule() {
        super("fpsboost", "Буст FPS",
                "Снижает дальность прорисовки, частицы, облака и тени, чтобы поднять FPS. "
                        + "При выключении возвращает ваши настройки.",
                Category.PERFORMANCE, "", false, false);
    }

    @Override
    public void onEnable(Minecraft mc) {
        Options o = mc.options;
        prevRender = o.renderDistance().get();
        prevSim = o.simulationDistance().get();
        prevMaxFps = o.framerateLimit().get();
        prevBlend = o.biomeBlendRadius().get();
        prevEntityScale = o.entityDistanceScaling().get();
        prevClouds = o.cloudStatus().get();
        prevParticles = o.particles().get();
        prevEntityShadows = o.entityShadows().get();

        o.renderDistance().set(Math.min(prevRender, 8));
        o.simulationDistance().set(Math.min(prevSim, 6));
        o.framerateLimit().set(260);
        o.biomeBlendRadius().set(0);
        o.entityDistanceScaling().set(0.75);
        o.cloudStatus().set(CloudStatus.OFF);
        o.particles().set(ParticleStatus.MINIMAL);
        o.entityShadows().set(false);
    }

    @Override
    public void onDisable(Minecraft mc) {
        restore(mc);
    }

    /** Puts the player's original settings back (also called when the game closes). */
    public void restore(Minecraft mc) {
        if (prevRender == null) return;
        Options o = mc.options;
        o.renderDistance().set(prevRender);
        o.simulationDistance().set(prevSim);
        o.framerateLimit().set(prevMaxFps);
        o.biomeBlendRadius().set(prevBlend);
        o.entityDistanceScaling().set(prevEntityScale);
        o.cloudStatus().set(prevClouds);
        o.particles().set(prevParticles);
        o.entityShadows().set(prevEntityShadows);
        prevRender = null;
    }
}
