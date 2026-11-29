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
    private static final int TITLE_BAR_HEIGHT = 15;
    private static final int CLOSE_AREA_SIZE = 18;
    private static final int ACCENT = 0xFFE0B94F;
    private static final int ACCENT_LIGHT = 0xFFF0D27A;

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
            int closeLeft = panelX + PANEL_WIDTH - CLOSE_AREA_SIZE;
            int closeTop = panelY;
            if (mouseX >= closeLeft && mouseX < panelX + PANEL_WIDTH
                && mouseY >= closeTop && mouseY < panelY + TITLE_BAR_HEIGHT) {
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
        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xC9101118);
        context.fill(x, y, x + PANEL_WIDTH, y + 1, 0xA8C5AA68);
        context.fill(x, y + PANEL_HEIGHT - 1, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xA8C5AA68);
        context.fill(x, y, x + 1, y + PANEL_HEIGHT, 0xA8C5AA68);
        context.fill(x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xA8C5AA68);

        // Subtle warm-yellow header gradient: strongest on the left and
        // smoothly fading to transparent toward the close-button side.
        int gradientLeft = x + 1;
        int gradientRight = x + PANEL_WIDTH - 1;
        int gradientWidth = gradientRight - gradientLeft;
        int gradientSteps = 48;
        for (int i = 0; i < gradientSteps; i++) {
            float fade = 1.0f - (float) i / (gradientSteps - 1);
            int alpha = Math.round(0x52 * fade);
            int color = (alpha << 24) | 0x00E0B94F;
            int left = gradientLeft + gradientWidth * i / gradientSteps;
            int right = gradientLeft + gradientWidth * (i + 1) / gradientSteps;
            context.fill(left, y + 1, right, y + TITLE_BAR_HEIGHT, color);
        }

        // Compact title bar. The close area is separated only by divider lines,
        // forming a clean square that matches the header height.
        int closeAreaX = x + PANEL_WIDTH - CLOSE_AREA_SIZE;
        boolean closeHovered = mouseX >= closeAreaX && mouseX < x + PANEL_WIDTH
            && mouseY >= y && mouseY < y + TITLE_BAR_HEIGHT;

        context.drawTextWithShadow(textRenderer, title, x + PADDING, y + 5, 0xFFE9E5D8);

        // One horizontal divider under the title bar and one vertical divider
        // defining the close-button square. No separate boxed button border.
        context.fill(x + 1, y + TITLE_BAR_HEIGHT, x + PANEL_WIDTH - 1,
            y + TITLE_BAR_HEIGHT + 1, 0xA8C5AA68);
        context.fill(closeAreaX, y + 1, closeAreaX + 1,
            y + TITLE_BAR_HEIGHT, 0xA8C5AA68);

        // Only the hover state adds a subtle translucent red tint to the square.
        if (closeHovered) {
            context.fill(closeAreaX + 1, y + 1, x + PANEL_WIDTH - 1,
                y + TITLE_BAR_HEIGHT, 0x70C94E4E);
        }
        int closeColor = closeHovered ? 0xFFFFEDED : 0xFFE7B4A8;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("×"),
            closeAreaX + CLOSE_AREA_SIZE / 2, y + 5, closeColor);

        int labelY = y + 24;
        drawSliderLabel(context, "X position", Config.x, x, labelY);
        drawSliderLabel(context, "Y position", Config.y, x, labelY + 25);
        drawSliderLabel(context, "Z position", Config.z, x, labelY + 50);
        drawSliderLabel(context, "Weapon scale", Config.scale, x, labelY + 75);
        String mistStatus = "M: ambient mist " + (Config.ambientMist ? "ON" : "OFF");
        context.drawText(textRenderer, Text.literal(mistStatus), x + PADDING, y + 122, 0xFFBEB7A5, false);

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
            // Translucent vanilla-style button surface with a soft vertical
            // highlight-to-shadow gradient, so the game world remains visible.
            int[] shades = isHovered()
                ? new int[] { 0xA07F91A5, 0x9874879B, 0x906B7F93, 0x8862778B,
                              0x80596F83, 0x78536579, 0x704B5D71, 0x68445468 }
                : new int[] { 0x806B7F94, 0x7C65798D, 0x78607488, 0x745B7084,
                              0x70566B7F, 0x6C51667A, 0x684C6175, 0x64475C70 };
            for (int i = 0; i < shades.length; i++) {
                int bandTop = top + height * i / shades.length;
                int bandBottom = top + height * (i + 1) / shades.length;
                context.fill(left + 1, bandTop, right - 1, bandBottom, shades[i]);
            }

            // Fine inner gloss gives the surface the familiar Minecraft menu-button feel.
            context.fill(left + 1, top + 1, right - 1, top + 2, 0x30FFFFFF);
            context.fill(left + 1, bottom - 2, right - 1, bottom - 1, 0x30000000);

            // Matching thin accent outline on all four sides.
            int border = isHovered() ? 0xB5E0C878 : 0x80C9B96F;
            context.fill(left, top, right, top + 1, border);
            context.fill(left, bottom - 1, right, bottom, border);
            context.fill(left, top, left + 1, bottom, border);
            context.fill(right - 1, top, right, bottom, border);
            int color = isHovered() ? 0xFFFFF3D5 : 0xFFE8E8E4;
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
            context.fill(left, trackY, right, trackY + 2, 0xFF34353A);
            context.fill(left, trackY, left + filled, trackY + 2, 0xFFE0B94F);
            int knobX = left + filled - 2;
            context.fill(knobX, trackY - 4, knobX + 5, trackY + 6,
                isHovered() ? 0xFFFFE08A : ACCENT_LIGHT);
            context.fill(knobX + 1, trackY - 3, knobX + 4, trackY + 5, ACCENT);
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
