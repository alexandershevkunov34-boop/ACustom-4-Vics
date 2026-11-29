package dev.alexandrs.acustom4vics;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.Consumer;

public final class SettingsScreen extends Screen {
    private static final int PANEL_WIDTH = 210;
    private static final int PANEL_HEIGHT = 154;
    private static final int PADDING = 8;
    private static final int TITLE_BAR_HEIGHT = 17;
    private static final int CLOSE_AREA_WIDTH = 14;
    private static final int CLOSE_AREA_HEIGHT = 13;
    private static final int ACCENT = 0xFF000080;
    private static final int ACCENT_LIGHT = 0xFF244A9A;

    private int panelX = -1;
    private int panelY = 8;
    private boolean dragging;
    private double dragOffsetX;
    private double dragOffsetY;

    private ConfigSlider[] sliders;
    private SoftButton resetButton;
    private SoftButton closeButton;

    public SettingsScreen() {
        super(Text.literal("ACustom 4 Vic's"));
    }

    @Override
    protected void init() {
        if (panelX < 0) panelX = Math.max(4, this.width - PANEL_WIDTH - 8);
        clampPanel();

        int sliderX = panelX + PADDING;
        int sliderWidth = PANEL_WIDTH - PADDING * 2;

        sliders = new ConfigSlider[] {
            new ConfigSlider(sliderX, panelY + 35, sliderWidth, 8, Config.x, -3f, 3f, v -> Config.x = v),
            new ConfigSlider(sliderX, panelY + 60, sliderWidth, 8, Config.y, -3f, 3f, v -> Config.y = v),
            new ConfigSlider(sliderX, panelY + 85, sliderWidth, 8, Config.z, -4f, 4f, v -> Config.z = v),
            new ConfigSlider(sliderX, panelY + 110, sliderWidth, 8, Config.scale, 0.1f, 4f, v -> Config.scale = v)
        };
        for (ConfigSlider slider : sliders) addDrawableChild(slider);

        int buttonWidth = (sliderWidth - 8) / 2;
        resetButton = new SoftButton(sliderX, panelY + 132, buttonWidth, 16, "Reset", () -> {
            Config.x = 0f;
            Config.y = 0f;
            Config.z = 0f;
            Config.scale = 1f;
            clearAndInit();
        });
        closeButton = new SoftButton(sliderX + buttonWidth + 8, panelY + 132,
            buttonWidth, 16, "Close", this::close);
        addDrawableChild(resetButton);
        addDrawableChild(closeButton);
    }

    private void clampPanel() {
        panelX = Math.max(0, Math.min(panelX, Math.max(0, width - PANEL_WIDTH)));
        panelY = Math.max(0, Math.min(panelY, Math.max(0, height - PANEL_HEIGHT)));
    }

    private void repositionWidgets() {
        if (sliders == null || resetButton == null || closeButton == null) return;
        int sliderX = panelX + PADDING;
        int sliderWidth = PANEL_WIDTH - PADDING * 2;
        for (int i = 0; i < sliders.length; i++) {
            sliders[i].setPosition(sliderX, panelY + 35 + i * 25);
        }
        int buttonWidth = (sliderWidth - 8) / 2;
        resetButton.setPosition(sliderX, panelY + 132);
        closeButton.setPosition(sliderX + buttonWidth + 8, panelY + 132);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isInsidePanel(mouseX, mouseY)) {
            int closeLeft = panelX + PANEL_WIDTH - CLOSE_AREA_WIDTH - 2;
            int closeTop = panelY + (TITLE_BAR_HEIGHT - CLOSE_AREA_HEIGHT) / 2;
            if (mouseX >= closeLeft && mouseX < closeLeft + CLOSE_AREA_WIDTH
                && mouseY >= closeTop && mouseY < closeTop + CLOSE_AREA_HEIGHT) {
                close();
                return true;
            }
            if (mouseY >= panelY && mouseY <= panelY + TITLE_BAR_HEIGHT) {
                dragging = true;
                dragOffsetX = mouseX - panelX;
                dragOffsetY = mouseY - panelY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && button == 0) {
            panelX = (int) Math.round(mouseX - dragOffsetX);
            panelY = (int) Math.round(mouseY - dragOffsetY);
            clampPanel();
            repositionWidgets();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private boolean isInsidePanel(double mouseX, double mouseY) {
        return mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH
            && mouseY >= panelY && mouseY <= panelY + PANEL_HEIGHT;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // No blur or dim overlay.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = panelX, y = panelY;
        // Windows 98-style frame and translucent light-gray client area.
        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xC8C0C0C0);
        context.fill(x, y, x + PANEL_WIDTH, y + 1, 0xB0404040);
        context.fill(x, y + PANEL_HEIGHT - 1, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xB0404040);
        context.fill(x, y, x + 1, y + PANEL_HEIGHT, 0xB0404040);
        context.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xB0404040);

        // Classic light-blue title bar with a dark navy gradient fading to the right.
        context.fill(x + 1, y + 1, x + PANEL_WIDTH - 1, y + TITLE_BAR_HEIGHT, 0xD078A8D8);
        int gradientLeft = x + 1;
        int gradientWidth = PANEL_WIDTH - 2;
        int gradientSteps = 48;
        for (int i = 0; i < gradientSteps; i++) {
            float fade = 1.0f - (float) i / (gradientSteps - 1);
            int alpha = Math.round(0x78 * fade);
            int color = (alpha << 24) | 0x00001870;
            int left = gradientLeft + gradientWidth * i / gradientSteps;
            int right = gradientLeft + gradientWidth * (i + 1) / gradientSteps;
            context.fill(left, y + 1, right, y + TITLE_BAR_HEIGHT, color);
        }

        int closeAreaX = x + PANEL_WIDTH - CLOSE_AREA_WIDTH - 2;
        int closeAreaY = y + (TITLE_BAR_HEIGHT - CLOSE_AREA_HEIGHT) / 2;
        boolean closeHovered = mouseX >= closeAreaX && mouseX < closeAreaX + CLOSE_AREA_WIDTH
            && mouseY >= closeAreaY && mouseY < closeAreaY + CLOSE_AREA_HEIGHT;

        context.drawTextWithShadow(textRenderer, title, x + PADDING, y + 5, 0xFFFFFFFF);

        // Small raised Windows 98 close button, centered and slightly shorter than the title bar.
        int closeFill = closeHovered ? 0xD0A8B8D0 : 0xD0C0C0C0;
        context.fill(closeAreaX, closeAreaY, closeAreaX + CLOSE_AREA_WIDTH,
            closeAreaY + CLOSE_AREA_HEIGHT, closeFill);
        context.fill(closeAreaX, closeAreaY, closeAreaX + CLOSE_AREA_WIDTH - 1,
            closeAreaY + 1, 0xE0FFFFFF);
        context.fill(closeAreaX, closeAreaY, closeAreaX + 1,
            closeAreaY + CLOSE_AREA_HEIGHT - 1, 0xE0FFFFFF);
        context.fill(closeAreaX + 1, closeAreaY + CLOSE_AREA_HEIGHT - 1,
            closeAreaX + CLOSE_AREA_WIDTH, closeAreaY + CLOSE_AREA_HEIGHT, 0xD0505050);
        context.fill(closeAreaX + CLOSE_AREA_WIDTH - 1, closeAreaY + 1,
            closeAreaX + CLOSE_AREA_WIDTH, closeAreaY + CLOSE_AREA_HEIGHT, 0xD0505050);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("×"),
            closeAreaX + CLOSE_AREA_WIDTH / 2, closeAreaY + 2,
            closeHovered ? 0xFF000080 : 0xFF202020);
        int labelY = y + 24;
        drawSliderLabel(context, "X position", Config.x, x, labelY);
        drawSliderLabel(context, "Y position", Config.y, x, labelY + 25);
        drawSliderLabel(context, "Z position", Config.z, x, labelY + 50);
        drawSliderLabel(context, "Weapon scale", Config.scale, x, labelY + 75);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawSliderLabel(DrawContext context, String label, float value, int panelX, int labelY) {
        var renderer = MinecraftClient.getInstance().textRenderer;
        context.drawText(renderer, Text.literal(label), panelX + PADDING, labelY, 0xFF202020, false);
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        context.drawText(renderer, Text.literal(formatted),
            panelX + PANEL_WIDTH - PADDING - renderer.getWidth(formatted), labelY, 0xFF000080, false);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void close() {
        Config.clamp();
        Config.save();
        if (client != null) client.setScreen(null);
    }

    private static final class SoftButton extends ClickableWidget {
        private final Runnable action;

        private SoftButton(int x, int y, int width, int height, String label, Runnable action) {
            super(x, y, width, height, Text.literal(label));
            this.action = action;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            int left = getX(), top = getY(), right = left + width, bottom = top + height;
            // Translucent classic Windows 98 gray button with raised bevel.
            int face = isHovered() ? 0xB8D0D0D0 : 0xA8C0C0C0;
            context.fill(left + 1, top + 1, right - 1, bottom - 1, face);
            context.fill(left + 1, top + 1, right - 1, top + 2, 0x38FFFFFF);
            context.fill(left + 1, bottom - 2, right - 1, bottom - 1, 0x30000000);
            // Raised top/left highlights and dark bottom/right bevel.
            context.fill(left, top, right, top + 1, 0xD0FFFFFF);
            context.fill(left, top, left + 1, bottom, 0xD0FFFFFF);
            context.fill(left + 1, bottom - 1, right, bottom, 0xD0505050);
            context.fill(right - 1, top + 1, right, bottom, 0xD0505050);
            int color = isHovered() ? 0xFF000080 : 0xFF202020;
            context.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                left + width / 2, top + (height - 8) / 2, color);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            action.run();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    private static final class ConfigSlider extends SliderWidget {
        private final float min, max;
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
            int trackY = getY() + getHeight() / 2 - 1;
            int left = getX() + 1, right = getX() + getWidth() - 1;
            int filled = (int) ((right - left) * value);
            context.fill(left, trackY, right, trackY + 2, 0xFF808080);
            context.fill(left, trackY, left + filled, trackY + 2, ACCENT);
            int knobX = left + filled - 3;
            context.fill(knobX, trackY - 4, knobX + 7, trackY + 7, 0xFFC0C0C0);
            context.fill(knobX, trackY - 4, knobX + 6, trackY - 3, 0xFFFFFFFF);
            context.fill(knobX, trackY - 4, knobX + 1, trackY + 6, 0xFFFFFFFF);
            context.fill(knobX + 1, trackY + 5, knobX + 7, trackY + 6, 0xFF404040);
            context.fill(knobX + 6, trackY - 3, knobX + 7, trackY + 6, 0xFF404040);
            if (isHovered()) {
                context.fill(knobX + 2, trackY - 2, knobX + 5, trackY + 4, 0xFF8FA9D8);
            }
        }

        private float actualValue() { return min + (float) value * (max - min); }
        private void syncConfig() { setter.accept(actualValue()); }

        @Override
        protected void updateMessage() {
            setMessage(Text.empty());
            if (setter != null) syncConfig();
        }

        @Override
        protected void applyValue() {
            if (setter != null) syncConfig();
        }
    }
}
