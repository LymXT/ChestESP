package com.example.mysecondmod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Client-side entry point for the ChestESP mod.
 * Through-wall highlight outlines for chests, trapped chests, ender chests,
 * shulker boxes, chest minecarts, barrels, hoppers, and furnaces.
 */
public class ChestESPClient implements ClientModInitializer {

    public static final String MOD_ID = "chestesp";

    /** Custom keybind category for ChestESP in Controls -> Key Binds. */
    private static final KeyMapping.Category KEY_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

    /** Number of client ticks between automatic container rescans. */
    private static final int SCAN_INTERVAL_TICKS = 12;

    /** Squared distance moved by the player that triggers an immediate rescan (8 blocks). */
    private static final double FORCE_RESCAN_DIST_SQ = 8.0 * 8.0;

    /** Immutable render entry stored in the tick-based container cache. */
    public record CachedContainer(AABB box, ESPCategory category) {
        public Vec3 center() {
            return box.getCenter();
        }
    }

    /** Key binding for toggling ESP (bound to 'V' by default). */
    private static KeyMapping toggleKey;

    /** Key binding for opening settings screen (bound to 'I' by default). */
    private static KeyMapping settingsKey;

    /** Current active state of the ESP (disabled by default until toggled on). */
    private static boolean enabled = false;

    /** Cached containers collected on client ticks to avoid per-frame chunk scanning. */
    private static final List<CachedContainer> CACHED_CONTAINERS = new ArrayList<>();
    private static int ticksSinceLastScan = SCAN_INTERVAL_TICKS;
    private static Vec3 lastScanPos = null;
    private static ClientLevel lastLevel = null;
    private static boolean needsRescan = true;

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (enabled) {
            requestRescan();
        } else {
            clearCache();
        }
    }

    /**
     * Marks the container cache as stale so the next client tick rescans immediately.
     */
    public static void requestRescan() {
        needsRescan = true;
        ticksSinceLastScan = SCAN_INTERVAL_TICKS;
    }

    /**
     * Clears all cached containers and resets scan tracking state (e.g. on world change or disconnect).
     */
    public static void clearCache() {
        CACHED_CONTAINERS.clear();
        lastScanPos = null;
        lastLevel = null;
        ticksSinceLastScan = SCAN_INTERVAL_TICKS;
        needsRescan = true;
    }

    @Override
    public void onInitializeClient() {
        // 1. Load persistent configuration
        ChestESPConfig.load();

        // 2. Register key bindings in the custom ChestESP category
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.chestesp.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_V,
                KEY_CATEGORY
        ));

        settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.chestesp.settings",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_I,
                KEY_CATEGORY
        ));

        // 3. Handle key presses and tick-based container caching
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                setEnabled(!enabled);
                if (client.player != null && ChestESPConfig.get().isToggleNotificationEnabled()) {
                    Component statusMessage = Component.literal("§6")
                            .append(Component.translatable("message.chestesp.prefix"))
                            .append(Component.literal("§f"))
                            .append(Component.translatable(enabled
                                    ? "message.chestesp.enabled"
                                    : "message.chestesp.disabled"));
                    client.player.sendOverlayMessage(statusMessage);
                }
            }

            while (settingsKey.consumeClick()) {
                if (client.player != null) {
                    client.gui.setScreen(new ChestESPScreen(client.gui.screen()));
                }
            }

            ClientLevel level = client.level;
            LocalPlayer player = client.player;
            if (level == null || player == null) {
                if (lastLevel != null || !CACHED_CONTAINERS.isEmpty()) {
                    clearCache();
                }
                return;
            }

            if (level != lastLevel) {
                clearCache();
                lastLevel = level;
            }

            if (!enabled) {
                return;
            }

            ticksSinceLastScan++;
            Vec3 playerPos = player.position();
            boolean movedFar = lastScanPos == null || playerPos.distanceToSqr(lastScanPos) >= FORCE_RESCAN_DIST_SQ;

            if (needsRescan || ticksSinceLastScan >= SCAN_INTERVAL_TICKS || movedFar) {
                scanContainers(level, player);
                lastScanPos = playerPos;
                ticksSinceLastScan = 0;
                needsRescan = false;
            }
        });

        // 4. Register render callback — reads directly from the precomputed cache
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            if (!enabled) return;

            Minecraft client = Minecraft.getInstance();
            if (client.level == null || client.player == null) {
                if (!CACHED_CONTAINERS.isEmpty()) {
                    clearCache();
                }
                return;
            }

            ChestESPConfig config = ChestESPConfig.get();
            CameraRenderState camState = context.levelState().cameraRenderState;
            boolean drawTracers = config.isTracersEnabled()
                    && camState != null
                    && camState.initialized
                    && camState.viewRotationMatrix != null;

            Vec3 camPos = null;
            Matrix4f bobbedView = null;
            Matrix4f invBobbedView = null;
            Vec3 tracerStart = null;
            if (drawTracers) {
                camPos = camState.pos;
                bobbedView = buildBobbedViewMatrix(client, camState);
                invBobbedView = new Matrix4f(bobbedView).invert();
                Vector3f startLocal = invBobbedView.transformPosition(0.0f, 0.0f, -0.25f, new Vector3f());
                tracerStart = camPos.add(startLocal.x, startLocal.y, startLocal.z);
            }

            for (CachedContainer container : CACHED_CONTAINERS) {
                ESPCategory category = container.category();
                if (!config.isCategoryEnabled(category)) continue;

                RenderUtils.renderGizmo(container.box(), category);
                if (drawTracers && config.isTracerCategoryEnabled(category)) {
                    Vec3 tracerEnd = RenderUtils.projectTracerTarget(
                            camPos,
                            container.center(),
                            bobbedView,
                            invBobbedView
                    );
                    RenderUtils.renderTracer(tracerStart, tracerEnd, category);
                }
            }
        });
    }

    /**
     * Combines the frame's camera view rotation matrix with Minecraft's view bobbing transform
     * so NDC (0, 0) in post-bob view space maps exactly to the crosshair on screen.
     */
    private static Matrix4f buildBobbedViewMatrix(Minecraft client, CameraRenderState camState) {
        Matrix4f viewMat = new Matrix4f(camState.viewRotationMatrix);
        if (client.options.bobView().get()
                && camState.entityRenderState != null
                && camState.entityRenderState.isPlayer) {
            float walkDist = camState.entityRenderState.backwardsInterpolatedWalkDistance;
            float bob = camState.entityRenderState.bob;
            PoseStack bobPose = new PoseStack();
            bobPose.translate(
                    Mth.sin(walkDist * (float) Math.PI) * bob * 0.5f,
                    -Math.abs(Mth.cos(walkDist * (float) Math.PI) * bob),
                    0.0f
            );
            bobPose.rotateDegrees(Axis.ZP, Mth.sin(walkDist * (float) Math.PI) * bob * 3.0f);
            bobPose.rotateDegrees(Axis.XP, Math.abs(Mth.cos(walkDist * (float) Math.PI - 0.2f) * bob) * 5.0f);
            return new Matrix4f(bobPose.last().pose()).mul(viewMat);
        }
        return viewMat;
    }

    private static void scanContainers(ClientLevel level, LocalPlayer player) {
        CACHED_CONTAINERS.clear();

        ChestESPConfig config = ChestESPConfig.get();
        double maxRadius = config.getScanRadius();
        double maxRadiusSq = maxRadius * maxRadius;

        Vec3 playerPos = player.position();
        int playerChunkX = player.getBlockX() >> 4;
        int playerChunkZ = player.getBlockZ() >> 4;
        int chunkRadius = (int) Math.ceil(maxRadius / 16.0);

        // 1. Scan block entities in loaded chunks surrounding the player
        for (int cx = playerChunkX - chunkRadius; cx <= playerChunkX + chunkRadius; cx++) {
            for (int cz = playerChunkZ - chunkRadius; cz <= playerChunkZ + chunkRadius; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;

                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    BlockEntity blockEntity = entry.getValue();
                    BlockPos pos = entry.getKey();
                    if (pos.distToCenterSqr(playerPos) > maxRadiusSq) continue;

                    // Trapped chests (check before ChestBlockEntity as TrappedChestBlockEntity extends ChestBlockEntity)
                    if (blockEntity instanceof TrappedChestBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.TRAPPED_CHEST)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getChestBoundingBox(level, pos),
                                    ESPCategory.TRAPPED_CHEST
                            ));
                        }
                    }
                    // Regular chests
                    else if (blockEntity instanceof ChestBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.CHEST)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getChestBoundingBox(level, pos),
                                    ESPCategory.CHEST
                            ));
                        }
                    }
                    // Ender chests
                    else if (blockEntity instanceof EnderChestBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.ENDER_CHEST)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getEnderChestBoundingBox(pos),
                                    ESPCategory.ENDER_CHEST
                            ));
                        }
                    }
                    // Shulker boxes of all colors
                    else if (blockEntity instanceof ShulkerBoxBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.SHULKER_BOX)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getShulkerBoundingBox(pos),
                                    ESPCategory.SHULKER_BOX
                            ));
                        }
                    }
                    // Barrels
                    else if (blockEntity instanceof BarrelBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.BARREL)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getBlockBoundingBox(pos),
                                    ESPCategory.BARREL
                            ));
                        }
                    }
                    // Hoppers
                    else if (blockEntity instanceof HopperBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.HOPPER)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getBlockBoundingBox(pos),
                                    ESPCategory.HOPPER
                            ));
                        }
                    }
                    // Furnaces, blast furnaces, and smokers
                    else if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                        if (config.isCategoryEnabled(ESPCategory.FURNACE)) {
                            CACHED_CONTAINERS.add(new CachedContainer(
                                    RenderUtils.getBlockBoundingBox(pos),
                                    ESPCategory.FURNACE
                            ));
                        }
                    }
                }
            }
        }

        // 2. Scan entities for rendering — chest minecarts (MinecartChest)
        if (config.isCategoryEnabled(ESPCategory.MINECART_CHEST)) {
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof MinecartChest minecart) {
                    if (minecart.position().distanceToSqr(playerPos) <= maxRadiusSq) {
                        CACHED_CONTAINERS.add(new CachedContainer(
                                minecart.getBoundingBox(),
                                ESPCategory.MINECART_CHEST
                        ));
                    }
                }
            }
        }
    }
}
