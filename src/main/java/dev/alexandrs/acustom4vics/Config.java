package dev.alexandrs.acustom4vics;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("acustom4vics.json");

    public static float x = 0.0f, y = 0.0f, z = 0.0f, scale = 1.0f;
    public static boolean ambientMist = false;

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
                    ambientMist = data.ambientMist;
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
            Files.writeString(FILE, GSON.toJson(new ConfigData(x, y, z, scale, ambientMist)));
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public static void clamp() {
        x = clamp(x, -3.0f, 3.0f);
        y = clamp(y, -3.0f, 3.0f);
        z = clamp(z, -4.0f, 4.0f);
        scale = clamp(scale, 0.10f, 4.0f);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    // Gson ignores obsolete keys in older config files.
    private record ConfigData(float x, float y, float z, float scale, boolean ambientMist) {}
}
