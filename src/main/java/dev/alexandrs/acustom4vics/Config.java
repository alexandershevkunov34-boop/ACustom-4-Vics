package dev.alexandrs.acustom4vics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("acustom4vics.json");

    public static float x = 0.0f, y = 0.0f, z = 0.0f, scale = 1.0f, fov = 90.0f;

    private Config() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ConfigData data = GSON.fromJson(Files.readString(FILE), ConfigData.class);
                if (data != null) {
                    x = data.x;
                    y = data.y;
                    z = data.z;
                    scale = data.scale;
                    fov = data.fov;
                }
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
        clamp();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(new ConfigData(x, y, z, scale, fov)));
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public static void clamp() {
        x = clamp(x, -1.5f, 1.5f);
        y = clamp(y, -1.5f, 1.5f);
        z = clamp(z, -2.0f, 2.0f);
        scale = clamp(scale, 0.25f, 2.5f);
        fov = clamp(fov, 30.0f, 120.0f);
    }

    /**
     * Converts the configured weapon FOV into a local held-item scale.
     * This is applied only to the first-person item matrix, never GameRenderer#getFov.
     * 90 degrees is neutral; smaller values enlarge the held item and larger values shrink it.
     */
    public static float weaponFovScale() {
        double halfAngle = Math.toRadians(clamp(fov, 30.0f, 120.0f) * 0.5);
        return (float) (1.0 / Math.tan(halfAngle));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private record ConfigData(float x, float y, float z, float scale, float fov) {}
}
