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
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 204;
    private static final int PADDING = 12;
    private static final int ACCENT = 0xFFC5AA68;
    private static final int ACCENT_LIGHT = 0xFFD8C58F;

    public SettingsScreen() {
        super(Text.literal("ACustom 4 Vic's"));
    }

    @Override
    protected void init() {
        int x = this.width - PANEL_WIDTH - 12;
        int y = 12;
        int sliderX = x + PADDING;
        int sliderWidth = PANEL_WIDTH - PADDING * 2;

        addSlider(Config.x, -3.0f, 3.0f, sliderX, y + 39, sliderWidth, value -> Config.x = value);
        addSlider(Config.y, -3.0f, 3.0f, sliderX, y + 75, sliderWidth, value -> Config.y = value);
        addSlider(Config.z, -4.0f, 4.0f, sliderX, y + 111, sliderWidth, value -> Config.z = value);
        addSlider(Config.scale, 0.10f, 4.0f, sliderX, y + 147, sliderWidth, value -> Config.scale = value);

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
            Config.x = 0.0f;
            Config.y = 0.0f;
            Config.z = 0.0f;
            Config.scale = 1.0f;
            clearAndInit();
        }).dimensions(sliderX, y + 176, 152, 18).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), button -> close())
            .dimensions(sliderX + 160, y + 176, 152, 18).build());
    }

    private void addSlider(float value, float min, float max, int x, int y, int width,
                           Consumer<Float> setter) {
        addDrawableChild(new ConfigSlider(x, y, width, 12, value, min, max, setter));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Keep the game world clear: no background blur.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = this.width - PANEL_WIDTH - 12;
        int y = 12;

        // Dark translucent panel with a restrained, one-pixel warm-gold outline.
        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xC9101118);
        context.fill(x, y, x + PANEL_WIDTH, y + 1, 0xA8C5AA68);
        context.fill(x, y + PANEL_HEIGHT - 1, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xA8C5AA68);
        context.fill(x, y, x + 1, y + PANEL_HEIGHT, 0xA8C5AA68);
        context.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xA8C5AA68);

        context.drawTextWithShadow(textRenderer, title, x + PADDING, y + 10, 0xFFE9E5D8);
        drawSliderLabel(context, "X position", Config.x, x, y + 27);
        drawSliderLabel(context, "Y position", Config.y, x, y + 63);
        drawSliderLabel(context, "Z position", Config.z, x, y + 99);
        drawSliderLabel(context, "Weapon scale", Config.scale, x, y + 135);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSliderLabel(DrawContext context, String label, float value, int panelX, int labelY) {
        var renderer = MinecraftClient.getInstance().textRenderer;
        context.drawText(renderer, Text.literal(label), panelX + PADDING, labelY, 0xFFE3E0D7, false);
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        context.drawText(renderer, Text.literal(formatted),
            panelX + PANEL_WIDTH - PADDING - renderer.getWidth(formatted), labelY, ACCENT_LIGHT, false);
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
        private final float min;
        private final float max;
        private final Consumer<Float> setter;

        private ConfigSlider(int x, int y, int width, int height, float initialValue,
                             float min, float max, Consumer<Float> setter) {
            super(x, y, width, height, Text.empty(),
                Math.max(0.0, Math.min(1.0, (initialValue - min) / (max - min))));
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
            applyValue();
        }

        @Override
        public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            int trackY = getY() + getHeight() / 2 - 2;
            int trackLeft = getX() + 1;
            int trackRight = getX() + getWidth() - 1;
            int trackWidth = Math.max(1, trackRight - trackLeft);
            int filledWidth = (int) (trackWidth * this.value);

            context.fill(trackLeft, trackY, trackRight, trackY + 4, 0xFF34353A);
            context.fill(trackLeft, trackY, trackLeft + filledWidth, trackY + 4, 0xFF9F8957);

            int knobX = trackLeft + filledWidth - 3;
            int knobColor = isHovered() ? 0xFFE4D1A0 : ACCENT_LIGHT;
            context.fill(knobX, trackY - 4, knobX + 6, trackY + 8, knobColor);
            context.fill(knobX + 1, trackY - 3, knobX + 5, trackY + 7, ACCENT);
        }

        private float actualValue() {
            return min + (float) this.value * (max - min);
        }

        private void syncConfig() {
            setter.accept(actualValue());
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.empty());
            if (setter != null) {
                syncConfig();
            }
        }

        @Override
        protected void applyValue() {
            if (setter != null) {
                syncConfig();
            }
        }
    }
}
