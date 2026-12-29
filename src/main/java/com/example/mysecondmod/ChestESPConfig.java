package com.example.mysecondmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lightweight JSON configuration manager for ChestESP (config/chestesp.json).
 */
public class ChestESPConfig {
    public static final int MIN_RADIUS = 8;
    public static final int MAX_RADIUS = 128;
    public static final int DEFAULT_RADIUS = 64;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("chestesp.json");

    private static ChestESPConfig instance = new ChestESPConfig();

    public int scanRadius = DEFAULT_RADIUS;
    public boolean tracersEnabled = false;
    public boolean toggleNotification = true;
    public Map<String, Boolean> categories = new LinkedHashMap<>();
    public Map<String, Boolean> tracerCategories = new LinkedHashMap<>();

    public ChestESPConfig() {
        ensureDefaults();
    }

    public static ChestESPConfig get() {
        if (instance == null) {
            instance = new ChestESPConfig();
        }
        return instance;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                ChestESPConfig loaded = GSON.fromJson(reader, ChestESPConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (Exception ignored) {
                instance = new ChestESPConfig();
            }
        } else {
            instance = new ChestESPConfig();
        }

        instance.ensureDefaults();
        save();
    }

    public static void save() {
        instance.ensureDefaults();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException ignored) {
            // Keep running safely if config directory is not writable.
        }
    }

    public void ensureDefaults() {
        scanRadius = clampRadius(scanRadius);
        if (categories == null) {
            categories = new LinkedHashMap<>();
        }
        if (tracerCategories == null) {
            tracerCategories = new LinkedHashMap<>();
        }
        for (ESPCategory category : ESPCategory.values()) {
            categories.putIfAbsent(category.name(), true);
            tracerCategories.putIfAbsent(category.name(), true);
        }
    }

    public void reset() {
        scanRadius = DEFAULT_RADIUS;
        tracersEnabled = false;
        if (categories == null) {
            categories = new LinkedHashMap<>();
        }
        if (tracerCategories == null) {
            tracerCategories = new LinkedHashMap<>();
        }
        categories.clear();
        tracerCategories.clear();
        for (ESPCategory category : ESPCategory.values()) {
            categories.put(category.name(), true);
            tracerCategories.put(category.name(), true);
        }
    }

    public int getScanRadius() {
        return clampRadius(scanRadius);
    }

    public void setScanRadius(int radius) {
        this.scanRadius = clampRadius(radius);
    }

    public boolean isTracersEnabled() {
        return tracersEnabled;
    }

    public void setTracersEnabled(boolean enabled) {
        this.tracersEnabled = enabled;
    }

    public boolean isToggleNotificationEnabled() {
        return toggleNotification;
    }

    public void setToggleNotificationEnabled(boolean enabled) {
        this.toggleNotification = enabled;
    }

    public boolean isCategoryEnabled(ESPCategory category) {
        return categories.getOrDefault(category.name(), true);
    }

    public void setCategoryEnabled(ESPCategory category, boolean enabled) {
        categories.put(category.name(), enabled);
    }

    public boolean isTracerCategoryEnabled(ESPCategory category) {
        return tracerCategories.getOrDefault(category.name(), true);
    }

    public void setTracerCategoryEnabled(ESPCategory category, boolean enabled) {
        tracerCategories.put(category.name(), enabled);
    }

    public static int clampRadius(int value) {
        return Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, value));
    }
}
