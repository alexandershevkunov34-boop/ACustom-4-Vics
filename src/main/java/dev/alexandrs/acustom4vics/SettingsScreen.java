package dev.alexandrs.acustom4vics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class SettingsScreen extends Screen {
    private final List<ConfigSlider> sliders = new ArrayList<>();

    public SettingsScreen() {
        super(Text.literal("ACustom 4 Vic's"));
    }

    @Override
    protected void init() {
        sliders.clear();

        int width = 220;
        int x = this.width / 2 - width / 2;
        int y = this.height / 2 - 78;

        addSlider("Weapon FOV", Config.fov, 30.0f, 120.0f, x, y, value -> Config.fov = value);
        y += 27;
        addSlider("X position", Config.x, -1.5f, 1.5f, x, y, value -> Config.x = value);
        y += 27;
        addSlider("Y position", Config.y, -1.5f, 1.5f, x, y, value -> Config.y = value);
        y += 27;
        addSlider("Z position", Config.z, -2.0f, 2.0f, x, y, value -> Config.z = value);
        y += 27;
        addSlider("Weapon scale", Config.scale, 0.25f, 2.5f, x, y, value -> Config.scale = value);
        y += 34;

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
            Config.x = 0.0f;
            Config.y = 0.0f;
            Config.z = 0.0f;
            Config.scale = 1.0f;
            Config.fov = 90.0f;
            clearAndInit();
        }).dimensions(x, y, 105, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Save & close"), button -> {
            Config.clamp();
            Config.save();
            close();
        }).dimensions(x + 115, y, 105, 20).build());
    }

    private void addSlider(String label, float value, float min, float max,
                           int x, int y, Consumer<Float> setter) {
        ConfigSlider slider = new ConfigSlider(x, y, 220, 20, label, value, min, max, setter);
        sliders.add(slider);
        addDrawableChild(slider);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 105, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        Config.clamp();
        Config.save();
        if (client != null) {
            client.setScreen(null);
        }
    }

    private static final class ConfigSlider extends SliderWidget {
        private final String label;
        private final float min;
        private final float max;
        private final Consumer<Float> setter;

        private ConfigSlider(int x, int y, int width, int height, String label,
                             float initialValue, float min, float max, Consumer<Float> setter) {
            super(x, y, width, height, Text.empty(),
                Math.max(0.0, Math.min(1.0, (initialValue - min) / (max - min))));

            this.label = label;
            this.min = min;
            this.max = max;
            this.setter = setter;

            // The superclass constructor can call updateMessage() before these fields exist.
            updateMessage();
            applyValue();
        }

        private float actualValue() {
            return min + (float) this.value * (max - min);
        }

        private void syncConfig() {
            if (setter != null) {
                setter.accept(actualValue());
            }
        }

        @Override
        protected void updateMessage() {
            // Avoid accessing subclass fields during SliderWidget's constructor.
            if (label == null || setter == null) {
                return;
            }

            setMessage(Text.literal(label + ": "
                + String.format(Locale.ROOT, "%.2f", actualValue())));
            // SliderWidget calls updateMessage as its value changes while dragging.
            syncConfig();
        }

        @Override
        protected void applyValue() {
            // SliderWidget calls this after a value change; keep config in sync as well.
            syncConfig();
        }
    }
}
