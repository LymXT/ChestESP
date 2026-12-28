package com.example.mysecondmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

    /** Key binding for toggling ESP (bound to 'V' by default). */
    private static KeyMapping toggleKey;

    /** Key binding for opening settings screen (bound to 'I' by default). */
    private static KeyMapping settingsKey;

    /** Current active state of the ESP (disabled by default until toggled on). */
    private static boolean enabled = false;

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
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

        // 3. Handle key presses during the client tick cycle
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                enabled = !enabled;
                if (client.player != null) {
                    Component statusMessage = Component.literal("§6")
                            .append(Component.translatable("message.chestesp.prefix"))
                            .append(Component.literal("§f"))
                            .append(Component.translatable(enabled
                                    ? "message.chestesp.enabled"
                                    : "message.chestesp.disabled"));
                    client.player.sendSystemMessage(statusMessage);
                }
            }

            while (settingsKey.consumeClick()) {
                if (client.player != null) {
                    client.gui.setScreen(new ChestESPScreen(client.gui.screen()));
                }
            }
        });

        // 4. Register render callback via Fabric LevelRenderEvents
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            if (!enabled) return;

            Minecraft client = Minecraft.getInstance();
            ClientLevel level = client.level;
            LocalPlayer player = client.player;
            if (level == null || player == null) return;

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
                        double distSq = pos.distToCenterSqr(playerPos);
                        if (distSq > maxRadiusSq) continue;

                        // Trapped chests (check before ChestBlockEntity as TrappedChestBlockEntity extends ChestBlockEntity)
                        if (blockEntity instanceof TrappedChestBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.TRAPPED_CHEST)) {
                                AABB aabb = RenderUtils.getChestBoundingBox(level, pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.TRAPPED_CHEST);
                            }
                        }
                        // Regular chests
                        else if (blockEntity instanceof ChestBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.CHEST)) {
                                AABB aabb = RenderUtils.getChestBoundingBox(level, pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.CHEST);
                            }
                        }
                        // Ender chests
                        else if (blockEntity instanceof EnderChestBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.ENDER_CHEST)) {
                                AABB aabb = RenderUtils.getEnderChestBoundingBox(pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.ENDER_CHEST);
                            }
                        }
                        // Shulker boxes of all colors
                        else if (blockEntity instanceof ShulkerBoxBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.SHULKER_BOX)) {
                                AABB aabb = RenderUtils.getShulkerBoundingBox(pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.SHULKER_BOX);
                            }
                        }
                        // Barrels
                        else if (blockEntity instanceof BarrelBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.BARREL)) {
                                AABB aabb = RenderUtils.getBlockBoundingBox(pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.BARREL);
                            }
                        }
                        // Hoppers
                        else if (blockEntity instanceof HopperBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.HOPPER)) {
                                AABB aabb = RenderUtils.getBlockBoundingBox(pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.HOPPER);
                            }
                        }
                        // Furnaces, blast furnaces, and smokers
                        else if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                            if (config.isCategoryEnabled(ESPCategory.FURNACE)) {
                                AABB aabb = RenderUtils.getBlockBoundingBox(pos);
                                RenderUtils.renderGizmo(aabb, ESPCategory.FURNACE);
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
                            RenderUtils.renderGizmo(minecart.getBoundingBox(), ESPCategory.MINECART_CHEST);
                        }
                    }
                }
            }
        });
    }
}
