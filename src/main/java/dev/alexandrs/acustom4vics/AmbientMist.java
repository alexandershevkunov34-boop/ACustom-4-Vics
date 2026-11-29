package dev.alexandrs.acustom4vics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Optional, purely ambient world mist.
 *
 * The effect is independent of held items, weapon state, and gameplay actions.
 */
public final class AmbientMist {
    private AmbientMist() {}

    public static void spawn(MinecraftClient client) {
        if (client.world == null || client.player == null) return;

        var random = ThreadLocalRandom.current();
        var player = client.player;

        // A sparse ring of soft vanilla cloud particles around the player.
        for (int i = 0; i < 2; i++) {
            double angle = random.nextDouble(0.0, Math.PI * 2.0);
            double radius = random.nextDouble(0.65, 1.45);
            double x = player.getX() + Math.cos(angle) * radius;
            double y = player.getY() + random.nextDouble(0.15, 1.55);
            double z = player.getZ() + Math.sin(angle) * radius;

            double velocityX = Math.cos(angle) * 0.006;
            double velocityY = random.nextDouble(0.001, 0.004);
            double velocityZ = Math.sin(angle) * 0.006;

            client.world.addParticle(
                ParticleTypes.CLOUD, x, y, z, velocityX, velocityY, velocityZ
            );
        }
    }
}
