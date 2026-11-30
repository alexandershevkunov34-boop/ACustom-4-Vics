package dev.alexandrs.acustom4vics.smoke;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Soft volumetric gunpowder smoke.
 *
 * Not pixel art: every puff is a 256x256 noise-shaped sprite sampled with bilinear filtering,
 * billboarded, slowly rotating, expanding, drifting with turbulence and fading smoothly.
 * It uses its own texture sheet (outside the blocky particle atlas), so nothing is nearest-filtered.
 */
public final class SmokeParticle extends Particle {
    private static final int VARIANTS = 4;
    private static final Identifier[] TEXTURES = new Identifier[VARIANTS];
    private static final ParticleTextureSheet[] SHEETS = new ParticleTextureSheet[VARIANTS];
    static final AtomicInteger ALIVE = new AtomicInteger();

    static {
        for (int i = 0; i < VARIANTS; i++) {
            final Identifier id = Identifier.of("acustom4vics", "textures/particle/smoke_" + i + ".png");
            TEXTURES[i] = id;
            SHEETS[i] = new ParticleTextureSheet() {
                @Override
                public BufferBuilder begin(Tessellator tessellator, TextureManager textureManager) {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.depthMask(false);
                    // NOT the particle shader: it discards every pixel with alpha < 0.1, which kills soft smoke.
                    RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
                    AbstractTexture texture = textureManager.getTexture(id);
                    texture.setFilter(true, false); // bilinear: smooth, never blocky
                    RenderSystem.setShaderTexture(0, id);
                    return tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
                }

                @Override
                public String toString() { return "ACUSTOM4VICS_SMOKE_" + id.getPath(); }
            };
        }
    }

    /** Emitter-side parameters of a single puff. */
    public static final class Params {
        public float startSize = 0.08f, endSize = 0.6f;
        public int life = 40;
        public float alpha = 0.5f;
        public float drag = 0.88f;
        public float buoyancy = 0.0012f;      // blocks / tick^2 upwards
        public float turbulence = 0.0035f;    // random drift strength
        public float startGray = 0.86f, endGray = 0.60f;
        public float spin = 0.03f;            // radians / tick
        public float glow = 0.0f;             // 0..1: extra block-light while the muzzle flash is still hot
    }

    private final float startSize, endSize, baseAlpha, drag, buoyancy, turbulence, startGray, endGray, spin, glow;
    private final int variant;
    private final float phaseA, phaseB, phaseC;
    private float angle, prevAngle;
    private boolean counted = true;

    private SmokeParticle(ClientWorld world, Vec3d pos, Vec3d vel, Params p) {
        super(world, pos.x, pos.y, pos.z);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        this.velocityX = vel.x;
        this.velocityY = vel.y;
        this.velocityZ = vel.z;
        this.maxAge = Math.max(6, p.life + r.nextInt(-4, 5));
        this.startSize = p.startSize * (0.85f + r.nextFloat() * 0.3f);
        this.endSize = p.endSize * (0.8f + r.nextFloat() * 0.4f);
        this.baseAlpha = p.alpha;
        this.drag = p.drag;
        this.buoyancy = p.buoyancy;
        this.turbulence = p.turbulence;
        this.startGray = p.startGray;
        this.endGray = p.endGray;
        this.spin = p.spin * (r.nextBoolean() ? 1f : -1f) * (0.5f + r.nextFloat());
        this.glow = p.glow;
        this.variant = r.nextInt(VARIANTS);
        this.phaseA = r.nextFloat() * 6.2831f;
        this.phaseB = r.nextFloat() * 6.2831f;
        this.phaseC = r.nextFloat() * 6.2831f;
        this.angle = this.prevAngle = r.nextFloat() * 6.2831f;
        this.gravityStrength = 0f;
        this.collidesWithWorld = true;
        this.setBoundingBoxSpacing(0.02f, 0.02f);
        ALIVE.incrementAndGet();
    }

    /** Spawns one puff. Returns false when the global particle cap is reached. */
    public static boolean spawn(Vec3d pos, Vec3d vel, Params p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || ALIVE.get() >= SmokeConfig.particleCap) return false;
        mc.particleManager.addParticle(new SmokeParticle(mc.world, pos, vel, p));
        return true;
    }

    @Override
    public void tick() {
        this.prevPosX = this.x;
        this.prevPosY = this.y;
        this.prevPosZ = this.z;
        this.prevAngle = this.angle;
        if (this.age++ >= this.maxAge) {
            this.markDead();
            return;
        }
        float t = (float) this.age / (float) this.maxAge;
        // Small coherent turbulence: puffs wander instead of flying on rails.
        float k = turbulence * (0.4f + 0.6f * t);
        this.velocityX += MathHelper.sin(this.age * 0.21f + phaseA) * k;
        this.velocityZ += MathHelper.cos(this.age * 0.17f + phaseB) * k;
        this.velocityY += MathHelper.sin(this.age * 0.13f + phaseC) * k * 0.5f + buoyancy;
        this.move(this.velocityX, this.velocityY, this.velocityZ);
        // Fast jet at first, then air drag takes over and the cloud just hangs and thins out.
        float d = drag + (1.0f - drag) * t * 0.5f;
        this.velocityX *= d;
        this.velocityY *= d;
        this.velocityZ *= d;
        this.angle += spin * (1.0f - t * 0.7f);
    }

    @Override
    public void markDead() {
        if (counted) {
            counted = false;
            ALIVE.decrementAndGet();
        }
        super.markDead();
    }

    private static float smooth(float a, float b, float x) {
        float t = MathHelper.clamp((x - a) / (b - a), 0f, 1f);
        return t * t * (3f - 2f * t);
    }

    @Override
    protected int getBrightness(float tint) {
        int base = super.getBrightness(tint);
        if (glow <= 0f) return base;
        float heat = 1.0f - smooth(0.0f, 0.18f, (this.age + tint) / this.maxAge);
        int block = Math.max(LightmapTextureManager.getBlockLightCoordinates(base), Math.round(13f * glow * heat));
        return LightmapTextureManager.pack(block, LightmapTextureManager.getSkyLightCoordinates(base));
    }

    @Override
    public void buildGeometry(VertexConsumer consumer, Camera camera, float tickDelta) {
        float t = MathHelper.clamp((this.age + tickDelta) / (float) this.maxAge, 0f, 1f);

        // Expansion: fast billow first, then it slowly keeps thinning out.
        float grow = 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
        float size = MathHelper.lerp(grow, startSize, endSize);

        // Alpha: soft fade in (no popping), long soft fade out.
        float fadeIn = smooth(0.0f, 0.07f, t);
        float fadeOut = 1.0f - smooth(0.30f, 1.0f, t);
        float a = baseAlpha * fadeIn * fadeOut * fadeOut;
        if (a <= 0.003f) return;

        float gray = MathHelper.lerp(smooth(0f, 1f, t), startGray, endGray);
        float r = gray, g = gray * 0.995f, b = gray * 1.02f; // a hint of cool tint

        Vec3d cam = camera.getPos();
        float px = (float) (MathHelper.lerp(tickDelta, this.prevPosX, this.x) - cam.getX());
        float py = (float) (MathHelper.lerp(tickDelta, this.prevPosY, this.y) - cam.getY());
        float pz = (float) (MathHelper.lerp(tickDelta, this.prevPosZ, this.z) - cam.getZ());

        Quaternionf q = new Quaternionf(camera.getRotation());
        q.rotateZ(MathHelper.lerp(tickDelta, prevAngle, angle));

        Vector3f[] c = {
            new Vector3f(-1f, -1f, 0f), new Vector3f(-1f, 1f, 0f),
            new Vector3f(1f, 1f, 0f), new Vector3f(1f, -1f, 0f)
        };
        for (Vector3f v : c) v.rotate(q).mul(size).add(px, py, pz);

        // The position-tex-color shader has no lightmap: shade by world light ourselves.
        int lm = this.getBrightness(tickDelta);
        float block = LightmapTextureManager.getBlockLightCoordinates(lm) / 15f;
        float sky = LightmapTextureManager.getSkyLightCoordinates(lm) / 15f * this.world.getSkyBrightness(tickDelta);
        float lit = 0.30f + 0.70f * Math.max(block, sky);
        r *= lit; g *= lit; b *= lit;
        consumer.vertex(c[0].x(), c[0].y(), c[0].z()).texture(1f, 1f).color(r, g, b, a);
        consumer.vertex(c[1].x(), c[1].y(), c[1].z()).texture(1f, 0f).color(r, g, b, a);
        consumer.vertex(c[2].x(), c[2].y(), c[2].z()).texture(0f, 0f).color(r, g, b, a);
        consumer.vertex(c[3].x(), c[3].y(), c[3].z()).texture(0f, 1f).color(r, g, b, a);
    }

    @Override
    public ParticleTextureSheet getType() { return SHEETS[variant]; }
}
