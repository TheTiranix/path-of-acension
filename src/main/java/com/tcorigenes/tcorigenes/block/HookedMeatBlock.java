// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import com.tcorigenes.tcorigenes.core.MeatChunks;
import com.tcorigenes.tcorigenes.core.StoneKnifeYield;
import com.tcorigenes.tcorigenes.item.MeatChunkItem;
import com.tcorigenes.tcorigenes.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** El gancho de Butcher's Delight con un trozo entero de carne colgado. Cada corte de cuchillo le saca un cuarto de lo que da; con el ultimo queda el gancho solo. */
@EventBusSubscriber(modid = "tcorigenes")
public class HookedMeatBlock extends HorizontalDirectionalBlock implements EntityBlock {
    private static final int LAST_CUT = 3;
    public static final IntegerProperty CUTS = IntegerProperty.create("cuts", 0, LAST_CUT), SIZE = IntegerProperty.create("size", 0, 4);
    private static final TagKey<Item> KNIVES = ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "tools/knives"));
    private static final ResourceLocation HOOK = ResourceLocation.fromNamespaceAndPath("butchersdelight", "hook");
    private static final VoxelShape SHAPE = box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public HookedMeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CUTS, 0).setValue(SIZE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CUTS, SIZE);
    }

    /** El gancho del otro mod atiende el click antes que el objeto: hay que llegar primero. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void hang(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockState hook = level.getBlockState(event.getPos());
        ItemStack chunk = event.getItemStack();
        if (!chunk.is(ModItems.MEAT_CHUNK.get()) || !HOOK.equals(ForgeRegistries.BLOCKS.getKey(hook.getBlock()))) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        if (level.isClientSide()) {
            return;
        }
        level.setBlockAndUpdate(event.getPos(), ModBlocks.HOOKED_MEAT.get().defaultBlockState().setValue(FACING, hook.getValue(FACING)).setValue(SIZE, MeatChunks.size(MeatChunkItem.mob(chunk))));
        if (level.getBlockEntity(event.getPos()) instanceof HookedMeatBlockEntity meat) {
            meat.hang(chunk);
        }
        level.playSound(null, event.getPos(), SoundEvents.BEEHIVE_DRIP, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (!event.getEntity().getAbilities().instabuild) {
            chunk.shrink(1);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack knife = player.getItemInHand(hand);
        if (!knife.is(KNIVES)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof HookedMeatBlockEntity meat) {
            int cuts = state.getValue(CUTS);
            if (cuts == 0) {
                meat.left.addAll(MeatChunks.fillet(server, player, pos, MeatChunkItem.mob(meat.chunk)));
            }
            boolean stone = StoneKnifeYield.isStone(knife);
            for (ItemStack stack : meat.left) {
                ItemStack piece = stack.split((stack.getCount() + LAST_CUT - cuts) / (LAST_CUT + 1 - cuts)); // lo que queda, en partes iguales entre los cortes que faltan
                if (stone && piece.isEdible()) {
                    piece.setCount(Math.max(1, piece.getCount() / 3));
                }
                popResource(level, pos, piece);
            }
            meat.left.removeIf(ItemStack::isEmpty);
            meat.setChanged();
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, getId(state));
            level.playSound(null, pos, SoundEvents.BEEHIVE_DRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlockAndUpdate(pos, cuts < LAST_CUT ? state.setValue(CUTS, cuts + 1) : ForgeRegistries.BLOCKS.getValue(HOOK).defaultBlockState().setValue(FACING, state.getValue(FACING)));
            knife.hurtAndBreak(1, player, cutter -> cutter.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Roto de un golpe: el gancho, y el trozo entero o lo que le quedaba. */
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(ForgeRegistries.ITEMS.getValue(HOOK))));
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof HookedMeatBlockEntity meat) {
            drops.addAll(state.getValue(CUTS) == 0 ? List.of(meat.chunk.copy()) : meat.left);
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos) instanceof HookedMeatBlockEntity meat ? meat.chunk.copy() : ItemStack.EMPTY;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HookedMeatBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
