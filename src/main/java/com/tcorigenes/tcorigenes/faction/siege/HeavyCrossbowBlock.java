// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.siege;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Ballesta pesada fija, la de las torres. La usa cualquiera: clic para agarrarla, clic para tirar, agacharse para soltarla. */
public class HeavyCrossbowBlock extends BaseEntityBlock {
    /** De que es, y con eso cuanto pega. */
    public enum Tier {
        WOOD(12.0F), STONE(14.0F), BRONZE(17.0F), IRON(18.0F), STEEL(21.0F), DARK_METAL(23.0F), ARCANE(26.0F), BLACK_STEEL(26.0F), NETHERITE(26.0F), GRAVITITE(26.0F);

        public final float damage;

        Tier(float damage) {
            this.damage = damage;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** El de las torres de ese reino en cada escalon de Riches, parejo con el equipo de sus guardias (GuardGear). size: una aldea o una villa no llega a lo mejor. */
        public static Tier of(Kingdom kingdom, int riches, int size) {
            Tier[] all = switch (kingdom) {
                case PATER_1 -> new Tier[] {WOOD, IRON, STEEL, GRAVITITE};
                case PATER_2, TEMPO -> new Tier[] {STONE, BRONZE, STEEL, ARCANE};
                case FILIS -> new Tier[] {WOOD, IRON, STEEL, BLACK_STEEL};
                case DEIROS_1 -> new Tier[] {STONE, BRONZE, STEEL, BLACK_STEEL};
                case DEIROS_2 -> new Tier[] {STONE, IRON, DARK_METAL, NETHERITE};
                case LUNA -> new Tier[] {STONE, IRON, STEEL, ARCANE};
                case MEIDRIS_1 -> new Tier[] {WOOD, BRONZE, DARK_METAL, BLACK_STEEL};
                case MEIDRIS_2 -> new Tier[] {WOOD, BRONZE, STEEL, ARCANE};
                case NYTHROS_1 -> new Tier[] {STONE, IRON, STEEL, ARCANE};
                case NYTHROS_2 -> new Tier[] {STONE, IRON, DARK_METAL, ARCANE};
                case HEREJE -> new Tier[] {WOOD, IRON, DARK_METAL, BLACK_STEEL};
            };
            return all[Math.min(riches, size + 1)];
        }
    }

    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 20.0, 14.0);
    public final Tier tier;

    public HeavyCrossbowBlock(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HorizontalDirectionalBlock.FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer user && level.getBlockEntity(pos) instanceof HeavyCrossbowBlockEntity crossbow) {
            crossbow.grab(user);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeavyCrossbowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.HEAVY_CROSSBOW_ENTITY.get(), level.isClientSide() ? HeavyCrossbowBlockEntity::clientTick : HeavyCrossbowBlockEntity::serverTick);
    }
}
