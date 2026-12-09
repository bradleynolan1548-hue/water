package com.sourcewaterhighlight;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Client-only. Tints a LONE water source block light pink when flowing water
 * is within a few blocks of it. Everything else keeps the normal biome water
 * color and the normal (resource pack) water textures.
 */
public class SourceWaterHighlightClient implements ClientModInitializer {

    /** Tint for the highlighted source block (0xRRGGBB). Change this to taste. */
    public static final int HIGHLIGHT_COLOR = 0xFFA0D0;

    /** How far (in blocks, each direction) to look for flowing water. */
    public static final int FLOW_SEARCH_RADIUS = 3;

    private static final int DEFAULT_WATER_COLOR = 0x3F76E4;

    @Override
    public void onInitializeClient() {
        FluidRenderHandlerRegistry.INSTANCE.register(
                Fluids.WATER,
                Fluids.FLOWING_WATER,
                new SimpleFluidRenderHandler(
                        SimpleFluidRenderHandler.WATER_STILL,
                        SimpleFluidRenderHandler.WATER_FLOWING,
                        SimpleFluidRenderHandler.WATER_OVERLAY,
                        0xFFFFFF
                ) {
                    @Override
                    public int getFluidColor(BlockAndTintGetter view, BlockPos pos, FluidState state) {
                        if (view == null || pos == null) {
                            return DEFAULT_WATER_COLOR;
                        }
                        if (isHighlightedSource(view, pos, state)) {
                            return HIGHLIGHT_COLOR;
                        }
                        return BiomeColors.getAverageWaterColor(view, pos);
                    }
                }
        );
    }

    /**
     * True when this is a water SOURCE with no other water source touching it
     * (so it is not part of a lake/pool) and flowing water is nearby.
     */
    static boolean isHighlightedSource(BlockAndTintGetter view, BlockPos pos, FluidState state) {
        if (state.getType() != Fluids.WATER) {
            return false; // flowing water, or not water: leave normal
        }
        try {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

            // Any touching source block -> part of a bigger body of water -> normal.
            for (Direction dir : Direction.values()) {
                m.setWithOffset(pos, dir);
                if (view.getFluidState(m).getType() == Fluids.WATER) {
                    return false;
                }
            }

            // Lone source: highlight only if flowing water is close by.
            int r = FLOW_SEARCH_RADIUS;
            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                        if (view.getFluidState(m).getType() == Fluids.FLOWING_WATER) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (RuntimeException e) {
            return false; // never crash chunk rendering
        }
    }
}
