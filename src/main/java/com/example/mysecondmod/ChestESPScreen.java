package com.example.mysecondmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Lightweight vanilla settings screen for ChestESP (no external config libraries).
 */
public class ChestESPScreen extends Screen {
    private final Screen parent;

    public ChestESPScreen(Screen parent) {
        super(Component.translatable("screen.chestesp.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ChestESPConfig config = ChestESPConfig.get();

        int centerX = this.width / 2;
        int startY = 42;

        // Top row: Scan radius slider (8..128 blocks) + Master Tracers toggle
        int sliderWidth = 212;
        int tracerMasterWidth = 148;
        int topGap = 8;
        int topLeft = centerX - (sliderWidth + topGap + tracerMasterWidth) / 2;

        this.addRenderableWidget(new RadiusSlider(
                topLeft,
                startY,
                sliderWidth,
                20,
                config
        ));

        this.addRenderableWidget(Button.builder(
                getTracersMasterLabel(config.isTracersEnabled()),
                button -> {
                    boolean newState = !config.isTracersEnabled();
                    config.setTracersEnabled(newState);
                    button.setMessage(getTracersMasterLabel(newState));
                }
        ).bounds(topLeft + sliderWidth + topGap, startY, tracerMasterWidth, 20).build());

        // 2-column grid: category toggle + compact tracer line toggle
        int catWidth = 128;
        int tracerBtnWidth = 48;
        int pairGap = 2;
        int pairTotal = catWidth + pairGap + tracerBtnWidth;
        int colGap = 12;
        int buttonHeight = 20;
        int rowSpacing = 24;
        int gridTop = startY + 32;

        ESPCategory[] categories = ESPCategory.values();
        for (int i = 0; i < categories.length; i++) {
            ESPCategory category = categories[i];
            int col = i % 2;
            int row = i / 2;
            int x = col == 0 ? centerX - pairTotal - colGap / 2 : centerX + colGap / 2;
            int y = gridTop + row * rowSpacing;

            this.addRenderableWidget(Button.builder(
                    getCategoryLabel(category, config.isCategoryEnabled(category)),
                    button -> {
                        boolean newState = !config.isCategoryEnabled(category);
                        config.setCategoryEnabled(category, newState);
                        button.setMessage(getCategoryLabel(category, newState));
                        ChestESPClient.requestRescan();
                    }
            ).bounds(x, y, catWidth, buttonHeight).build());

            this.addRenderableWidget(Button.builder(
                    getCategoryTracerLabel(config.isTracerCategoryEnabled(category)),
                    button -> {
                        boolean newState = !config.isTracerCategoryEnabled(category);
                        config.setTracerCategoryEnabled(category, newState);
                        button.setMessage(getCategoryTracerLabel(newState));
                    }
            ).bounds(x + catWidth + pairGap, y, tracerBtnWidth, buttonHeight).build());
        }

        // Bottom Reset / Done buttons
        int rows = (categories.length + 1) / 2;
        int bottomY = Math.max(gridTop + rows * rowSpacing + 16, this.height - 34);
        int actionWidth = 120;
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.chestesp.reset"),
                button -> {
                    config.reset();
                    ChestESPClient.requestRescan();
                    this.rebuildWidgets();
                }
        ).bounds(centerX - actionWidth - 5, bottomY, actionWidth, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.chestesp.done"),
                button -> onClose()
        ).bounds(centerX + 5, bottomY, actionWidth, 20).build());
    }

    private Component getTracersMasterLabel(boolean enabled) {
        return Component.translatable("screen.chestesp.tracers")
                .append(Component.literal(": "))
                .append(Component.translatable(enabled ? "screen.chestesp.on" : "screen.chestesp.off"));
    }

    private Component getCategoryLabel(ESPCategory category, boolean enabled) {
        return Component.translatable(category.getTranslationKey())
                .append(Component.literal(": "))
                .append(Component.translatable(enabled ? "screen.chestesp.on" : "screen.chestesp.off"));
    }

    private Component getCategoryTracerLabel(boolean enabled) {
        return Component.translatable("screen.chestesp.tracer_short")
                .append(Component.literal(": "))
                .append(Component.translatable(enabled ? "screen.chestesp.on" : "screen.chestesp.off"));
    }

    //? if >=26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, 18, 0xFFFFFFFF);
    }
    *///? } else {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(this.font, this.title, this.width / 2, 18, 0xFFFFFFFF);
    }
    //? }

    @Override
    public void onClose() {
        ChestESPConfig.save();
        ChestESPClient.requestRescan();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private static class RadiusSlider extends AbstractSliderButton {
        private final ChestESPConfig config;

        RadiusSlider(int x, int y, int width, int height, ChestESPConfig config) {
            super(
                    x,
                    y,
                    width,
                    height,
                    Component.translatable("screen.chestesp.radius", config.getScanRadius()),
                    toNormalized(config.getScanRadius())
            );
            this.config = config;
        }

        private static double toNormalized(int radius) {
            return (double) (radius - ChestESPConfig.MIN_RADIUS)
                    / (double) (ChestESPConfig.MAX_RADIUS - ChestESPConfig.MIN_RADIUS);
        }

        private int toRadius(double value) {
            double raw = ChestESPConfig.MIN_RADIUS
                    + value * (ChestESPConfig.MAX_RADIUS - ChestESPConfig.MIN_RADIUS);
            return ChestESPConfig.clampRadius((int) Math.round(raw));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.translatable("screen.chestesp.radius", config.getScanRadius()));
        }

        @Override
        protected void applyValue() {
            config.setScanRadius(toRadius(this.value));
            ChestESPClient.requestRescan();
        }
    }
}
