package dev.alexandrs.acustom4vics;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.Consumer;

public final class SettingsScreen extends Screen {
    private static final int PANEL_WIDTH = 250;
    private static final int PANEL_HEIGHT = 156;
    private static final int PADDING = 8;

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
            sliderX, y + 50, sliderWidth, value -> Config.y = value);
        addSlider("Z position", Config.z, -4.0f, 4.0f,
            sliderX, y + 73, sliderWidth, value -> Config.z = value);
        addSlider("Weapon scale", Config.scale, 0.10f, 4.0f,
            sliderX, y + 96, sliderWidth, value -> Config.scale = value);

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
            Config.x = 0.0f;
            Config.y = 0.0f;
            Config.z = 0.0f;
            Config.scale = 1.0f;
            clearAndInit();
        }).dimensions(sliderX, y + 125, 108, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), button -> close())
            .dimensions(sliderX + 112, y + 125, 108, 18).build());
    }

    private void addSlider(String label, float value, float min, float max,
                           int x, int y, int width, Consumer<Float> setter) {
        addDrawableChild(new ConfigSlider(x, y, width, 18, label, value, min, max, setter));
    }

    // Prevent Minecraft's default background blur from affecting the world or this panel.
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Intentionally do not draw a blurred background.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = this.width - PANEL_WIDTH - 12;
        int y = 12;

        // Compact HUD-style panel: the world remains visible behind it.
        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xD9101118);
        // Bright yellow frame around the compact settings panel.\n        context.fill(x, y, x + PANEL_WIDTH, y + 2, 0xFFFFC928);\n        context.fill(x, y + PANEL_HEIGHT - 2, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFFFFC928);\n        context.fill(x, y, x + 2, y + PANEL_HEIGHT, 0xFFFFC928);\n        context.fill(x + PANEL_WIDTH - 2, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFFFFC928);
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

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            int trackY = getY() + getHeight() / 2 - 2;
            int trackLeft = getX() + 2;
            int trackRight = getX() + getWidth() - 2;
            int trackWidth = Math.max(1, trackRight - trackLeft);
            int filledWidth = (int) (trackWidth * this.value);

            // Thin dark track with a yellow progress segment and yellow handle.
            context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFF24262C);
            context.fill(trackLeft, trackY, trackLeft + filledWidth, trackY + 4, 0xFFFFC928);
            int knobX = trackLeft + filledWidth - 2;
            context.fill(knobX, trackY - 3, knobX + 4, trackY + 7, 0xFFFFE08A);
            context.fill(knobX + 1, trackY - 2, knobX + 3, trackY + 6, 0xFFFFB900);

            int textColor = isHovered() ? 0xFFFFFF55 : 0xFFFFFFFF;
            context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer,
                getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, textColor);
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
