package dev.alexandrs.acustom4vics.smoke;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** User-tunable smoke settings: config/acustom4vics_smoke.json (reload with /gunsmoke reload). */
public final class SmokeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("acustom4vics_smoke.json");

    /** Master switch. */
    public static boolean enabled = true;
    /** Global multiplier for the number of particles per shot (0.2 .. 3). */
    public static float intensity = 1.0f;
    /** Multipliers for the two emitters. */
    public static float muzzleScale = 1.0f;
    public static float breechScale = 1.0f;
    /** Smoke that keeps leaking from barrel / ejection port after the last shot. */
    public static boolean lingering = true;
    /** Hard cap of simultaneously alive smoke particles (protects FPS during full-auto). */
    public static int particleCap = 450;
    /** Shooters further than this (blocks) from the camera get no smoke. */
    public static double maxDistance = 48.0;
    /** Smoke for other players / third-person camera. */
    public static boolean thirdPerson = true;
    /** Corrects hand-FOV vs world-FOV so the breech point sits on the model at any FOV setting. */
    public static boolean firstPersonFovCorrection = true;

    private SmokeConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled; intensity = d.intensity; muzzleScale = d.muzzleScale;
                    breechScale = d.breechScale; lingering = d.lingering; particleCap = d.particleCap;
                    maxDistance = d.maxDistance; thirdPerson = d.thirdPerson;
                    firstPersonFovCorrection = d.firstPersonFovCorrection;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        intensity = Math.max(0.0f, Math.min(3.0f, intensity));
        muzzleScale = Math.max(0.0f, Math.min(4.0f, muzzleScale));
        breechScale = Math.max(0.0f, Math.min(4.0f, breechScale));
        particleCap = Math.max(20, Math.min(4000, particleCap));
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(new Data()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Gson snapshot (defaults are the current static values).
    private static final class Data {
        boolean enabled = SmokeConfig.enabled;
        float intensity = SmokeConfig.intensity;
        float muzzleScale = SmokeConfig.muzzleScale;
        float breechScale = SmokeConfig.breechScale;
        boolean lingering = SmokeConfig.lingering;
        int particleCap = SmokeConfig.particleCap;
        double maxDistance = SmokeConfig.maxDistance;
        boolean thirdPerson = SmokeConfig.thirdPerson;
        boolean firstPersonFovCorrection = SmokeConfig.firstPersonFovCorrection;
    }
}
