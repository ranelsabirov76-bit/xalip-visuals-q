package dev.xalip.visuals.fx;

import dev.xalip.visuals.XalipVisuals;
import dev.xalip.visuals.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;

import java.util.Random;

/** Cosmetic feedback when you hit something: particles, an extra sound and a hit marker flash. */
public final class HitEffects {
    private static final Random RNG = new Random();
    private static long lastHit = -10_000L;

    private static final ParticleOptions[] PARTICLES = {
            ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.HEART, ParticleTypes.FLAME
    };
    private static final SoundEvent[] SOUNDS = {
            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundEvents.ARROW_HIT_PLAYER, SoundEvents.PLAYER_LEVELUP
    };
    private static final float[] PITCHES = {1.4f, 1.3f, 1.2f, 1.6f};

    private HitEffects() {}

    public static long lastHit() { return lastHit; }

    public static void onAttack(Minecraft mc, Entity target) {
        lastHit = System.currentTimeMillis();
        if (mc.level == null) return;

        Module fx = find("hitfx");
        if (fx != null && fx.enabled()) {
            ParticleOptions type = PARTICLES[Math.floorMod(fx.mode(), PARTICLES.length)];
            double y = target.getY() + target.getBbHeight() * 0.6;
            for (int i = 0; i < 10; i++) {
                mc.level.addParticle(type, target.getX(), y, target.getZ(),
                        (RNG.nextDouble() - 0.5) * 0.5,
                        RNG.nextDouble() * 0.4,
                        (RNG.nextDouble() - 0.5) * 0.5);
            }
        }

        Module snd = find("hitsound");
        if (snd != null && snd.enabled()) {
            int i = Math.floorMod(snd.mode(), SOUNDS.length);
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SOUNDS[i], PITCHES[i]));
        }
    }

    private static Module find(String id) {
        for (Module m : XalipVisuals.modules.all()) {
            if (m.id().equals(id)) return m;
        }
        return null;
    }
}
