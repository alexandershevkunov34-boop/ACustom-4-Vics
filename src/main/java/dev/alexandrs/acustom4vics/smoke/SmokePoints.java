package dev.alexandrs.acustom4vics.smoke;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.joml.Vector3f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-weapon smoke emitters.
 *
 * Coordinates are RAW Blockbench / Bedrock model coordinates of the gun's *.geo.json
 * (the same numbers you see in Blockbench), so they can be tuned by eye.
 *
 *   ref     - pivot of the weapon's own "muzzleflash" bone (Point Blank reports its world position;
 *             everything else is measured relative to it). Do not change unless the model changes.
 *   muzzle  - where the muzzle smoke is born (default = ref).
 *   breech  - where the ejection-port / bolt smoke is born.
 *   muzzlePower / breechPower - per-weapon amount multipliers.
 *   breechEnabled / breechDelayMs - turn the breech emitter off, or delay it (bolt-actions, pumps).
 *
 * Built-in table: assets/acustom4vics/smoke_points.json (generated from the Point Blank 2.2.0 models).
 * Your overrides: config/acustom4vics_smoke_points.json (same format, only the guns / fields you change).
 */
public final class SmokePoints {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Entry>>() {}.getType();
    private static final Path USER_FILE =
        FabricLoader.getInstance().getConfigDir().resolve("acustom4vics_smoke_points.json");

    private static volatile Map<String, Entry> table = new HashMap<>();

    public static final class Entry {
        public float[] ref;
        public float[] muzzle;
        public float[] breech;
        public float muzzlePower = 1.0f;
        public float breechPower = 1.0f;
        /** false = no breech smoke at all (revolvers, break-actions, minigun, grenade launcher). */
        public boolean breechEnabled = true;
        /** Bolt-actions / pumps: the port smoke appears when the action is cycled, not at the shot. */
        public int breechDelayMs = 0;

        /** Muzzle emitter offset from the muzzleflash bone, in blocks of model space (X already mirrored). */
        public Vector3f muzzleOffset() { return delta(muzzle != null ? muzzle : ref); }

        /** Breech emitter offset from the muzzleflash bone, in blocks of model space (X already mirrored). */
        public Vector3f breechOffset() { return delta(breech); }

        public boolean hasBreech() { return breechEnabled && ref != null && breech != null && breech.length >= 3; }

        private Vector3f delta(float[] p) {
            if (ref == null || p == null || p.length < 3 || ref.length < 3) return new Vector3f();
            // GeckoLib bakes bone X mirrored (baked.x = -raw.x); +Z is backwards, muzzle points to -Z.
            return new Vector3f(-(p[0] - ref[0]) / 16f, (p[1] - ref[1]) / 16f, (p[2] - ref[2]) / 16f);
        }
    }

    private SmokePoints() {}

    public static Entry get(String gunId) { return table.get(gunId); }

    public static int size() { return table.size(); }

    public static void load() {
        Map<String, Entry> merged = new HashMap<>();
        try (InputStream in = SmokePoints.class.getResourceAsStream("/assets/acustom4vics/smoke_points.json")) {
            if (in != null) {
                Map<String, Entry> builtin = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), MAP_TYPE);
                if (builtin != null) merged.putAll(builtin);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        try {
            if (Files.exists(USER_FILE)) {
                Map<String, Entry> user = GSON.fromJson(Files.readString(USER_FILE), MAP_TYPE);
                if (user != null) {
                    for (Map.Entry<String, Entry> e : user.entrySet()) {
                        Entry base = merged.get(e.getKey());
                        Entry u = e.getValue();
                        if (u == null) continue;
                        if (base != null) {
                            if (u.ref == null) u.ref = base.ref;
                            if (u.muzzle == null) u.muzzle = base.muzzle;
                            if (u.breech == null) u.breech = base.breech;
                        }
                        merged.put(e.getKey(), u);
                    }
                }
            } else {
                Files.createDirectories(USER_FILE.getParent());
                Files.writeString(USER_FILE, "{\n}\n");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        table = merged;
    }
}
