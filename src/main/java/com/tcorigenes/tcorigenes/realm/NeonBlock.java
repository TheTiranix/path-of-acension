// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.joml.Vector3f;

/** El neon de Synthetic Wasteland. El que nacio ahi esta cargado y se mina punto por punto (NeonMining); el que puso alguien ya se descargo y se rompe como cualquiera. */
public class NeonBlock extends Block {
    public static final BooleanProperty PLACED = BooleanProperty.create("placed");
    private final Vector3f color;

    NeonBlock(Properties properties, int color) {
        super(properties);
        this.color = new Vector3f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        registerDefaultState(stateDefinition.any().setValue(PLACED, false));
    }

    public static boolean isCharged(BlockState state) {
        return state.getBlock() instanceof NeonBlock && !state.getValue(PLACED);
    }

    public Vector3f color() {
        return color;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PLACED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PLACED, true);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (isCharged(state) && random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.15, pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 1.15,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.15, random.nextGaussian() * 0.04, random.nextGaussian() * 0.04, random.nextGaussian() * 0.04);
        }
    }
}
