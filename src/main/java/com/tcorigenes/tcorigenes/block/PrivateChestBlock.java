// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Cofre privado de un reino: el que lo abre roba (ver faction.social.Crimes). El que pone un jugador es un cofre comun. */
public class PrivateChestBlock extends ChestBlock {
    public PrivateChestBlock(Properties properties) {
        super(properties, ModBlocks.PRIVATE_CHEST_ENTITY::get);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrivateChestBlockEntity(pos, state);
    }

    /** Siempre suelto: no se juntan de a dos. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState other, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos from) {
        return super.updateShape(state, side, other, level, pos, from).setValue(TYPE, net.minecraft.world.level.block.state.properties.ChestType.SINGLE);
    }
}
