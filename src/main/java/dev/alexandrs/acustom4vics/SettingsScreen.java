package dev.alexandrs.acustom4vics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.Consumer;

public final class SettingsScreen extends Screen {
    private static final int PANEL_WIDTH = 270;
    private static final int PANEL_HEIGHT = 164;
    private static final int PADDING = 10;

    public SettingsScreen() {
        super(Text.literal("ACustom 4 Vic's"));
    }

    @Override
    protected void init() {
        int x = this.width - PANEL_WIDTH - 12;
        int y = 12;
        int sliderX = x + PADDING;
        int sliderWidth = PANEL_WIDTH - PADDING * 2;

        addSlider("X position", Config.x, -3.0f, 3.0f,
            sliderX, y + 27, sliderWidth, value -> Config.x = value);
        addSlider("Y position", Config.y, -3.0f, 3.0f,
            sliderX, y + 52, sliderWidth, value -> Config.y = value);
        addSlider("Z position", Config.z, -4.0f, 4.0f,
            sliderX, y + 77, sliderWidth, value -> Config.z = value);
        addSlider("Weapon scale", Config.scale, 0.10f, 4.0f,
            sliderX, y + 102, sliderWidth, value -> Config.scale = value);

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
            Config.x = 0.0f;
            Config.y = 0.0f;
            Config.z = 0.0f;
            Config.scale = 1.0f;
            clearAndInit();
        }).dimensions(sliderX, y + 132, 118, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), button -> close())
            .dimensions(sliderX + 122, y + 132, 118, 20).build());
    }

    private void addSlider(String label, float value, float min, float max,
                           int x, int y, int width, Consumer<Float> setter) {
        addDrawableChild(new ConfigSlider(x, y, width, 20, label, value, min, max, setter));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = this.width - PANEL_WIDTH - 12;
        int y = 12;

        // Compact HUD-style panel: the world remains visible behind it.
        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xD9101118);
        context.fill(x, y, x + PANEL_WIDTH, y + 1, 0xFF777F9A);
        context.fill(x, y + PANEL_HEIGHT - 1, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFF343846);
        context.fill(x, y, x + 1, y + PANEL_HEIGHT, 0xFF777F9A);
        context.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFF343846);
        context.drawTextWithShadow(textRenderer, title, x + PADDING, y + 9, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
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
            updateMessage();
            applyValue();
        }

        private float actualValue() {
            return min + (float) this.value * (max - min);
        }

        private void syncConfig() {
            setter.accept(actualValue());
        }

        @Override
        protected void updateMessage() {
            if (label == null || setter == null) {
                return;
            }
            setMessage(Text.literal(label + ": "
                + String.format(Locale.ROOT, "%.2f", actualValue())));
            syncConfig();
        }

        @Override
        protected void applyValue() {
            if (setter != null) {
                syncConfig();
            }
        }
    }
}
