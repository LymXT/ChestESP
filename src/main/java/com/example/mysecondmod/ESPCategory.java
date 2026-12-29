package com.example.mysecondmod;

/**
 * Storage object categories for ChestESP highlighting and their ARGB color configurations.
 */
public enum ESPCategory {
    /**
     * Regular chests — vibrant orange color (#FF8800).
     */
    CHEST(0xFFFF8800, 0x33FF8800, "category.chestesp.chest"),

    /**
     * Trapped chests — pure crimson red color (#FF1111).
     */
    TRAPPED_CHEST(0xFFFF1111, 0x33FF1111, "category.chestesp.trapped_chest"),

    /**
     * Ender chests — electric cyan color (#00DDFF).
     */
    ENDER_CHEST(0xFF00DDFF, 0x3300DDFF, "category.chestesp.ender_chest"),

    /**
     * Shulker boxes of all colors — neon purple color (#CC00FF).
     */
    SHULKER_BOX(0xFFCC00FF, 0x33CC00FF, "category.chestesp.shulker_box"),

    /**
     * Chest minecarts — bright yellow color (#FFFF00).
     */
    MINECART_CHEST(0xFFFFFF00, 0x33FFFF00, "category.chestesp.minecart_chest"),

    /**
     * Barrels — warm amber/brown color (#B86B2D).
     */
    BARREL(0xFFB86B2D, 0x33B86B2D, "category.chestesp.barrel"),

    /**
     * Hoppers — steel gray color (#9AA0A6).
     */
    HOPPER(0xFF9AA0A6, 0x339AA0A6, "category.chestesp.hopper"),

    /**
     * Furnaces, blast furnaces, and smokers — brick red-orange color (#D94F1E).
     */
    FURNACE(0xFFD94F1E, 0x33D94F1E, "category.chestesp.furnace");

    private final int strokeColor;
    private final int fillColor;
    private final String translationKey;

    ESPCategory(int strokeColor, int fillColor, String translationKey) {
        this.strokeColor = strokeColor;
        this.fillColor = fillColor;
        this.translationKey = translationKey;
    }

    public int getStrokeColor() {
        return strokeColor;
    }

    public int getFillColor() {
        return fillColor;
    }

    /**
     * Returns the category color with softened alpha (~60%) for tracer lines.
     */
    public int getTracerColor() {
        return (0x99 << 24) | (strokeColor & 0x00FFFFFF);
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
