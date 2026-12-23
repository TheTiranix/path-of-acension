// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.compat.LootrCompat;
import com.tcorigenes.tcorigenes.compat.LootrPrivateChest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Cofre privado de un reino: el que lo abre roba (ver faction.social.Crimes). El que pone un jugador es un cofre comun. */
public class PrivateChestBlock extends ChestBlock {
    /** Los que guardan lo mejor de la ciudad: tienen alarma (ver faction.social.Alarm). */
    public static final BooleanProperty SECRET = BooleanProperty.create("secret");

    public PrivateChestBlock(Properties properties) {
        super(properties, ModBlocks.PRIVATE_CHEST_ENTITY::get);
        registerDefaultState(defaultBlockState().setValue(SECRET, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SECRET);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlocks.PRIVATE_CHEST_ENTITY.get().create(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide() && LootrCompat.LOADED && !isChestBlockedAt(level, pos) && LootrPrivateChest.open(this, level, pos, player)) {
            return InteractionResult.CONSUME;
        }
        return super.use(state, level, pos, player, hand, hit);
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
