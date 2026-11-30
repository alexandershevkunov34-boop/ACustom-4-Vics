package dev.alexandrs.acustom4vics.smoke;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Gunpowder smoke for Vic's Point Blank: a burst at the muzzle and a small one at the ejection port
 * on every shot, then thin wisps that keep leaking while the weapon is hot.
 */
public final class GunSmoke {
    private static final boolean PB = FabricLoader.getInstance().isModLoaded("pointblank");

    /** Guns that are currently "hot" and still leaking smoke. */
    private static final Map<UUID, Hot> HOT = new HashMap<>();
    private static ClientWorld lastWorld;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("acustom4vics-smoke");
    private static boolean debug;
    private static int attached;
    /** Breech smoke that is due later (bolt-action / pump cycling). */
    private static final java.util.List<Delayed> PENDING = new java.util.ArrayList<>();

    private static final class Delayed {
        int entityId;
        Object state;
        String gun;
        long due;
        float amount, rawPower;
    }

    private static final class Hot {
        int entityId;
        Object state;
        String gun;
        long lastShot;
        long nextEmit;
        float heat;
    }

    /** World-space description of where this gun's two emitters are right now. */
    private static final class Frame {
        Vec3d muzzle, breech, fwd, up, right;
        boolean hasBreech;
        float breechSide = 1f;
    }

    private GunSmoke() {}

    // ---------------------------------------------------------------- lifecycle

    public static void init() {
        SmokeConfig.load();
        SmokePoints.load();
        ClientTickEvents.END_CLIENT_TICK.register(GunSmoke::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("gunsmoke")
                .then(ClientCommandManager.literal("reload").executes(ctx -> {
                    SmokeConfig.load();
                    SmokePoints.load();
                    ctx.getSource().sendFeedback(Text.literal("[gunsmoke] reloaded: " + SmokePoints.size() + " weapons"));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(ClientCommandManager.literal("debug").executes(ctx -> {
                    debug = !debug;
                    ctx.getSource().sendFeedback(Text.literal("[gunsmoke] debug " + (debug ? "ON" : "OFF")
                        + " | listeners attached: " + attached + " | points: " + SmokePoints.size()));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(ClientCommandManager.literal("test").executes(ctx -> {
                    MinecraftClient mc = MinecraftClient.getInstance();
                    if (mc.player == null) return 0;
                    ItemStack stack = mc.player.getMainHandStack();
                    Object state = PB ? PbBridge.mainHeldState(mc.player) : null;
                    if (state == null) {
                        ctx.getSource().sendFeedback(Text.literal("[gunsmoke] hold a Point Blank gun first"));
                        return 0;
                    }
                    onShot(mc.player, state, PbBridge.idOf(state), stack);
                    return Command.SINGLE_SUCCESS;
                }))));
    }

    /** Called by GunClientStateMixin. */
    public static void attach(Object state) {
        if (PB) {
            PbBridge.attach(state);
            if (++attached <= 3) LOG.info("[gunsmoke] shot listener attached to a Point Blank gun state (#{})", attached);
        }
    }

    // ---------------------------------------------------------------- shots

    /** One shot fired by {@code entity}. Safe to call from the render/tick thread only. */
    public static void onShot(LivingEntity entity, Object state, UUID stateId, ItemStack stack) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!SmokeConfig.enabled || mc.world == null || entity == null || entity.getWorld() != mc.world) return;
        boolean fp = isFirstPerson(entity);
        if (!fp && !SmokeConfig.thirdPerson) return;
        Camera cam = mc.gameRenderer.getCamera();
        double maxD = SmokeConfig.maxDistance;
        if (entity.squaredDistanceTo(cam.getPos()) > maxD * maxD) return;

        String gun = Registries.ITEM.getId(stack.getItem()).getPath();
        SmokePoints.Entry pt = SmokePoints.get(gun);
        long now = mc.world.getTime();

        Hot h = HOT.computeIfAbsent(stateId, k -> new Hot());
        long gap = h.lastShot == 0 ? 99 : now - h.lastShot;
        float burst = gap <= 0 ? 0.5f : gap == 1 ? 0.6f : gap <= 2 ? 0.8f : 1.0f; // fewer puffs per shot in full-auto
        h.entityId = entity.getId();
        h.state = state;
        h.gun = gun;
        h.lastShot = now;
        h.nextEmit = now + 2;
        h.heat = Math.min(1.0f, h.heat + 0.12f);

        Frame f = resolve(entity, state, pt, fp);
        if (debug || attached == 0) {
            String msg = "[gunsmoke] shot gun=" + gun + " fp=" + fp + " points=" + (pt != null)
                + " muzzle=" + String.format("%.2f,%.2f,%.2f", f.muzzle.x, f.muzzle.y, f.muzzle.z)
                + " breech=" + f.hasBreech + " alive=" + SmokeParticle.ALIVE.get();
            LOG.info(msg);
            if (debug) mc.inGameHud.getChatHud().addMessage(Text.literal(msg));
        }
        float mp = pt == null ? 1f : pt.muzzlePower;
        float bp = pt == null ? 1f : pt.breechPower;
        emitMuzzle(f, mp * SmokeConfig.muzzleScale * SmokeConfig.intensity * burst);
        if (f.hasBreech) {
            float amount = bp * SmokeConfig.breechScale * SmokeConfig.intensity * burst;
            if (pt != null && pt.breechDelayMs > 0) {
                Delayed d = new Delayed();
                d.entityId = entity.getId();
                d.state = state;
                d.gun = gun;
                d.due = now + Math.max(1, Math.round(pt.breechDelayMs / 50f));
                d.amount = amount;
                d.rawPower = bp;
                PENDING.add(d);
            } else {
                emitBreech(f, amount, bp);
            }
        }
    }

    // ---------------------------------------------------------------- lingering smoke

    private static void tick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            HOT.clear();
            PENDING.clear();
            SmokeParticle.ALIVE.set(0);
        }
        if (mc.world == null || mc.isPaused()) return;
        long now = mc.world.getTime();
        if (!PENDING.isEmpty()) {
            Iterator<Delayed> pi = PENDING.iterator();
            while (pi.hasNext()) {
                Delayed d = pi.next();
                if (now < d.due) continue;
                pi.remove();
                net.minecraft.entity.Entity pe = mc.world.getEntityById(d.entityId);
                if (pe instanceof LivingEntity pl && holds(pl, d.gun)) {
                    Frame pf = resolve(pl, d.state, SmokePoints.get(d.gun), isFirstPerson(pl));
                    if (pf.hasBreech) emitBreech(pf, d.amount, d.rawPower);
                }
            }
        }
        if (HOT.isEmpty()) return;
        Iterator<Map.Entry<UUID, Hot>> it = HOT.entrySet().iterator();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        while (it.hasNext()) {
            Hot h = it.next().getValue();
            h.heat = Math.max(0f, h.heat - 0.012f);
            long since = now - h.lastShot;
            long window = 22 + Math.round(h.heat * 70f);
            net.minecraft.entity.Entity e = mc.world.getEntityById(h.entityId);
            if (!SmokeConfig.lingering || since > window || !(e instanceof LivingEntity living)
                || !holds(living, h.gun)) {
                it.remove();
                continue;
            }
            if (now < h.nextEmit) continue;
            h.nextEmit = now + 2 + r.nextInt(3);
            boolean fp = isFirstPerson(living);
            if (!fp && !SmokeConfig.thirdPerson) continue;
            Frame f = resolve(living, h.state, SmokePoints.get(h.gun), fp);
            float fade = 1.0f - (float) since / (float) window;
            emitWisps(f, fade * (0.35f + 0.65f * h.heat) * SmokeConfig.intensity, since < 24);
        }
    }

    private static boolean holds(LivingEntity e, String gun) {
        return gun.equals(Registries.ITEM.getId(e.getMainHandStack().getItem()).getPath())
            || gun.equals(Registries.ITEM.getId(e.getOffHandStack().getItem()).getPath());
    }

    private static boolean isFirstPerson(LivingEntity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return e == mc.player && mc.options.getPerspective().isFirstPerson();
    }

    // ---------------------------------------------------------------- geometry

    private static Vec3d[] valid(Vec3d[] pd, Vec3d eye) {
        if (pd == null || pd.length < 2 || pd[0] == null || pd[1] == null) return null;
        if (pd[0].squaredDistanceTo(eye) > 36.0 || pd[1].lengthSquared() < 0.5) return null; // stale / bogus
        return pd;
    }

    private static Frame resolve(LivingEntity e, Object state, SmokePoints.Entry pt, boolean fp) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Camera cam = mc.gameRenderer.getCamera();
        Vec3d eye = e.getEyePos();
        Frame f = new Frame();

        Vec3d[] flash = PB && state != null ? valid(PbBridge.positionAndDirection(state, fp, false), eye) : null;
        Vec3d[] att = PB && state != null ? valid(PbBridge.positionAndDirection(state, fp, true), eye) : null;
        Vec3d[] main = flash != null ? flash : att;

        Vec3d dir = main != null ? main[1].normalize() : e.getRotationVec(1.0f).normalize();
        Vec3d upRef = new Vec3d(0, 1, 0);
        if (fp) {
            Vector3f u = cam.getRotation().transform(new Vector3f(0f, 1f, 0f));
            upRef = new Vec3d(u.x(), u.y(), u.z());
        }
        Vec3d up = upRef.subtract(dir.multiply(upRef.dotProduct(dir)));
        if (up.lengthSquared() < 1.0e-4) up = new Vec3d(0, 0, 1);
        up = up.normalize();
        Vec3d right = dir.crossProduct(up).normalize();
        f.fwd = dir;
        f.up = up;
        f.right = right;

        if (main == null) {
            // No pose captured yet (gun not rendered so far): approximate a held rifle.
            f.muzzle = eye.add(dir.multiply(1.0)).add(right.multiply(0.2)).subtract(up.multiply(0.22));
            f.breech = eye.add(dir.multiply(0.35)).add(right.multiply(0.16)).subtract(up.multiply(0.2));
            f.hasBreech = pt != null;
            f.breechSide = 1f;
            return f;
        }

        Matrix4f pose = PB && state != null && flash != null ? PbBridge.muzzlePose(state, fp) : null;

        // Muzzle: the attachment muzzle (suppressor, brake...) if Point Blank has one, else the gun's own.
        if (att != null && flash != null && att[0].subtract(flash[0]).dotProduct(dir) > -0.05
            && att[0].squaredDistanceTo(flash[0]) < 9.0) {
            f.muzzle = att[0];
        } else if (pt != null && flash != null) {
            f.muzzle = flash[0].add(offset(pt.muzzleOffset(), pose, dir, up, right, fp, cam));
        } else {
            f.muzzle = main[0];
        }

        if (pt != null && pt.hasBreech() && flash != null) {
            Vector3f d = pt.breechOffset();
            f.breech = flash[0].add(offset(d, pose, dir, up, right, fp, cam));
            f.hasBreech = true;
            f.breechSide = d.x() < -0.001f ? -1f : 1f;
        }
        return f;
    }

    /**
     * Model-space delta (blocks, +X right, +Y up, +Z back) -> world-space offset.
     * The scale and roll come from Point Blank's own muzzle pose, so every weapon (and the first-person
     * size / position set in this mod's settings screen) is respected automatically.
     */
    private static Vec3d offset(Vector3f d, Matrix4f pose, Vec3d dir, Vec3d up, Vec3d right,
                                boolean fp, Camera cam) {
        Vec3d off = null;
        if (pose != null) {
            Vector3f fw = pose.transformDirection(0f, 0f, -1f, new Vector3f());
            if (fw.lengthSquared() > 1.0e-8f) {
                fw.normalize();
                if (fw.x() * dir.x + fw.y() * dir.y + fw.z() * dir.z > 0.97) {
                    Vector3f v = pose.transformDirection(d.x(), d.y(), d.z(), new Vector3f());
                    off = new Vec3d(v.x(), v.y(), v.z());
                }
            }
            if (off == null) {
                Vector3f s = pose.getScale(new Vector3f());
                float k = (s.x() + s.y() + s.z()) / 3f;
                if (k > 0.01f && k < 20f) {
                    off = right.multiply(d.x() * k).add(up.multiply(d.y() * k)).subtract(dir.multiply(d.z() * k));
                }
            }
        }
        if (off == null) {
            off = right.multiply(d.x()).add(up.multiply(d.y())).subtract(dir.multiply(d.z()));
        }
        if (fp && SmokeConfig.firstPersonFovCorrection) {
            // Point Blank un-projects the muzzle from the 70-degree hand view to the world FOV;
            // lateral offsets must follow the same mapping or the breech drifts off the model.
            double fov = MinecraftClient.getInstance().options.getFov().getValue();
            float k = (float) (Math.tan(Math.toRadians(fov * 0.5)) / Math.tan(Math.toRadians(35.0)));
            Vector3f look = cam.getRotation().transform(new Vector3f(0f, 0f, -1f));
            Vec3d l = new Vec3d(look.x(), look.y(), look.z());
            Vec3d par = l.multiply(off.dotProduct(l));
            off = par.add(off.subtract(par).multiply(k));
        }
        return off;
    }

    // ---------------------------------------------------------------- emitters

    private static int count(float x) {
        int c = (int) x;
        if (ThreadLocalRandom.current().nextFloat() < x - c) c++;
        return c;
    }

    private static Vec3d spread(Frame f, double speed, double cone) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double a = r.nextGaussian() * cone, b = r.nextGaussian() * cone;
        return f.fwd.add(f.right.multiply(a)).add(f.up.multiply(b)).normalize().multiply(speed);
    }

    private static void emitMuzzle(Frame f, float amount) {
        if (amount <= 0f) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();

        // 1) hot jet: fast, narrow, born glowing from the muzzle flash, then decelerates hard.
        for (int i = count(6.0f * amount); i > 0; i--) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.07f + r.nextFloat() * 0.05f;
            p.endSize = 0.50f + r.nextFloat() * 0.30f;
            p.life = 26;
            p.alpha = 0.46f;
            p.drag = 0.79f;
            p.buoyancy = 0.0010f;
            p.turbulence = 0.0040f;
            p.glow = 0.9f;
            Vec3d pos = f.muzzle.add(f.fwd.multiply(r.nextDouble() * 0.05));
            SmokeParticle.spawn(pos, spread(f, 0.12 + r.nextDouble() * 0.20, 0.10), p);
        }
        // 2) billow ring: slower puffs pushed sideways by the blast wave.
        for (int i = count(3.0f * amount); i > 0; i--) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.06f;
            p.endSize = 0.42f + r.nextFloat() * 0.20f;
            p.life = 40;
            p.alpha = 0.34f;
            p.drag = 0.90f;
            p.buoyancy = 0.0016f;
            p.turbulence = 0.0050f;
            double ang = r.nextDouble() * Math.PI * 2;
            double sp = 0.035 + r.nextDouble() * 0.05;
            Vec3d vel = f.right.multiply(Math.cos(ang) * sp).add(f.up.multiply(Math.sin(ang) * sp))
                .add(f.fwd.multiply(0.03 + r.nextDouble() * 0.08));
            SmokeParticle.spawn(f.muzzle.add(f.fwd.multiply(0.04)), vel, p);
        }
        // 3) the cloud that stays hanging in front of the barrel.
        for (int i = count(1.4f * amount); i > 0; i--) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.12f;
            p.endSize = 0.70f + r.nextFloat() * 0.25f;
            p.life = 75;
            p.alpha = 0.20f;
            p.drag = 0.93f;
            p.buoyancy = 0.0022f;
            p.turbulence = 0.0035f;
            p.startGray = 0.80f;
            p.endGray = 0.58f;
            SmokeParticle.spawn(f.muzzle.add(f.fwd.multiply(0.10)), spread(f, 0.025, 0.30), p);
        }
    }

    private static void emitBreech(Frame f, float amount, float rawPower) {
        if (amount <= 0f) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        // rocket launchers: a real backblast out of the rear tube
        double back = 0.015 + 0.05 * Math.max(0f, rawPower - 1f);
        for (int i = count(2.6f * amount); i > 0; i--) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.035f + r.nextFloat() * 0.02f;
            p.endSize = 0.22f + r.nextFloat() * 0.12f + 0.05f * Math.max(0f, rawPower - 1f);
            p.life = 30;
            p.alpha = 0.30f;
            p.drag = 0.90f;
            p.buoyancy = 0.0016f;
            p.turbulence = 0.0030f;
            p.glow = 0.4f;
            Vec3d vel = f.right.multiply(f.breechSide * (0.02 + r.nextDouble() * 0.03))
                .add(f.up.multiply(0.012 + r.nextDouble() * 0.02))
                .subtract(f.fwd.multiply(back + r.nextDouble() * 0.02));
            SmokeParticle.spawn(f.breech, vel, p);
        }
        // one slow wisp that rises from the port
        if (r.nextFloat() < 0.7f * Math.min(1f, amount)) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.04f;
            p.endSize = 0.20f;
            p.life = 60;
            p.alpha = 0.16f;
            p.drag = 0.94f;
            p.buoyancy = 0.0026f;
            p.turbulence = 0.0030f;
            SmokeParticle.spawn(f.breech, f.up.multiply(0.015).add(f.right.multiply(f.breechSide * 0.01)), p);
        }
    }

    private static void emitWisps(Frame f, float amount, boolean breechToo) {
        if (amount <= 0.02f) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (r.nextFloat() < Math.min(1f, amount * 1.2f)) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.045f;
            p.endSize = 0.30f + r.nextFloat() * 0.10f;
            p.life = 48 + r.nextInt(28);
            p.alpha = 0.07f + 0.13f * amount;
            p.drag = 0.94f;
            p.buoyancy = 0.0030f;
            p.turbulence = 0.0028f;
            SmokeParticle.spawn(f.muzzle, spread(f, 0.012, 0.35), p);
        }
        if (breechToo && f.hasBreech && r.nextFloat() < 0.5f * Math.min(1f, amount * 1.5f)) {
            SmokeParticle.Params p = new SmokeParticle.Params();
            p.startSize = 0.03f;
            p.endSize = 0.17f;
            p.life = 40 + r.nextInt(20);
            p.alpha = 0.05f + 0.09f * amount;
            p.drag = 0.94f;
            p.buoyancy = 0.0028f;
            p.turbulence = 0.0025f;
            SmokeParticle.spawn(f.breech, f.up.multiply(0.012), p);
        }
    }
}
