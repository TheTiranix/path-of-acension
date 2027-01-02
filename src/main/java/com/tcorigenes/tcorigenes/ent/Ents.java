// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ent;

import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.BiomeTags;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** En que arboles hay un ent dormido, y que los despierta. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Ents {
    /** Uno de cada tantos abedules y manglares, sin importar el bioma. Lo decide su lugar y no el azar: asi vale tambien para los mapas ya hechos, y el mismo arbol da siempre lo mismo. */
    private static final int ONE_IN = 15;
    private static final int PER_SECOND = 30, WAITING = 1500;
    private static final Deque<ChunkPos> NEW = new ArrayDeque<>();

    /** El tronco que esta hachando cada jugador, y desde cuando. */
    private record Chop(BlockPos pos, long since) {
    }

    private static final Map<UUID, Chop> CHOPPING = new HashMap<>();

    private Ents() {
    }

    // ---------------------------------------------------------------- donde duermen

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            synchronized (NEW) {
                NEW.add(event.getChunk().getPos());
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) {
            return;
        }
        for (int i = 0; i < PER_SECOND; i++) {
            ChunkPos chunk;
            synchronized (NEW) {
                chunk = NEW.poll();
            }
            if (chunk == null) {
                return;
            }
            if (level.areEntitiesLoaded(chunk.toLong()) && level.isLoaded(chunk.getWorldPosition().offset(-8, 0, -8)) && level.isLoaded(chunk.getWorldPosition().offset(24, 0, 24))) {
                settle(level, chunk);
            } else { // esta en el borde de lo cargado: cuando el jugador avance van a estar los de al lado
                synchronized (NEW) {
                    if (NEW.size() < WAITING) {
                        NEW.add(chunk);
                    }
                }
            }
        }
    }

    private static boolean isHome(BlockState log) {
        return log.is(BlockTags.BIRCH_LOGS) || log.is(BlockTags.MANGROVE_LOGS);
    }

    private static boolean isChosen(ServerLevel level, BlockPos foot) {
        return Math.floorMod(Mth.murmurHash3Mixer(Long.hashCode(foot.asLong() ^ level.getSeed())), ONE_IN) == 0;
    }

    private static boolean isGround(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    private static void settle(ServerLevel level, ChunkPos chunk) {
        for (int column = 0; column < 256; column++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, chunk.getBlockAt(column & 15, 0, column >> 4)).below();
            if (!isHome(level.getBlockState(at))) {
                continue;
            }
            while (level.getBlockState(at).is(BlockTags.LOGS)) {
                at = at.below();
            }
            BlockPos foot = at.above();
            if (isGround(level.getBlockState(at)) && isChosen(level, foot) && level.getEntitiesOfClass(EntEntity.class, new AABB(foot).inflate(1.0)).isEmpty()) {
                sleep(level, foot);
            }
        }
    }

    /** Hace crecer un arbol mediano ahi, de la madera del bioma: el que va a ser un ent puesto con un huevo o un comando. */
    static void grow(ServerLevel level, BlockPos foot) {
        var biome = level.getBiome(foot);
        Block log = biome.is(BiomeTags.IS_TAIGA) ? Blocks.SPRUCE_LOG : biome.is(BiomeTags.IS_JUNGLE) ? Blocks.JUNGLE_LOG : biome.is(BiomeTags.IS_SAVANNA) ? Blocks.ACACIA_LOG : Blocks.OAK_LOG;
        Block leaf = log == Blocks.SPRUCE_LOG ? Blocks.SPRUCE_LEAVES : log == Blocks.JUNGLE_LOG ? Blocks.JUNGLE_LEAVES : log == Blocks.ACACIA_LOG ? Blocks.ACACIA_LEAVES : Blocks.OAK_LEAVES;
        int high = 6 + level.random.nextInt(2);
        BlockState leaves = leaf.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (BlockPos at : BlockPos.betweenClosed(foot.offset(-2, high - 3, -2), foot.offset(2, high + 1, 2))) {
            int out = Math.abs(at.getX() - foot.getX()) + Math.abs(at.getZ() - foot.getZ()), up = at.getY() - foot.getY() - high;
            if (out <= (up >= 0 ? 1 : up == -1 ? 2 : 3) && level.getBlockState(at).canBeReplaced()) {
                level.setBlock(at, leaves, Block.UPDATE_CLIENTS);
            }
        }
        for (int y = 0; y < high; y++) {
            level.setBlock(foot.above(y), log.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Pone un ent dormido en el arbol que tiene ahi el pie. */
    public static boolean sleep(ServerLevel level, BlockPos foot) {
        List<BlockPos> tree = EntEntity.treeAt(level, foot);
        EntEntity ent = tree == null ? null : ModEntityTypes.ENT_TREE.get().create(level);
        if (ent == null) {
            return false;
        }
        ent.moveTo(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, 0.0F, 0.0F);
        ent.setPersistenceRequired();
        return level.addFreshEntity(ent);
    }

    // ---------------------------------------------------------------- que los despierta

    /** Antes que nadie: el bloque no se rompe ni suelta nada. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && wake(level, event.getPos(), event.getState(), event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    /** Apenas le aparece la primera grieta: no hace falta terminar de romperlo. */
    @SubscribeEvent
    public static void onHit(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && isHome(player.level().getBlockState(event.getPos()))) {
            CHOPPING.put(player.getUUID(), new Chop(event.getPos().immutable(), player.level().getGameTime()));
        } else {
            CHOPPING.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onChop(TickEvent.PlayerTickEvent event) {
        if (CHOPPING.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Chop chop = CHOPPING.get(player.getUUID());
        if (chop == null) {
            return;
        }
        BlockState log = player.level().getBlockState(chop.pos);
        if (log.getDestroyProgress(player, player.level(), chop.pos) * (player.level().getGameTime() - chop.since + 1) >= 0.1F) {
            CHOPPING.remove(player.getUUID());
            wake(player.serverLevel(), chop.pos, log, player);
        }
    }

    /** Descortezarlo tambien lo despierta. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStrip(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && event.getItemStack().getItem() instanceof AxeItem
                && wake(level, event.getPos(), level.getBlockState(event.getPos()), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static boolean wake(ServerLevel level, BlockPos pos, BlockState state, LivingEntity culprit) {
        if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
            return false;
        }
        for (EntEntity ent : level.getEntitiesOfClass(EntEntity.class, new AABB(pos).inflate(7.0, 16.0, 7.0), EntEntity::isAsleep)) {
            List<BlockPos> tree = EntEntity.treeAt(level, ent.blockPosition());
            if (tree != null && tree.contains(pos)) {
                ent.wake(culprit);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        synchronized (NEW) {
            NEW.clear();
        }
        CHOPPING.clear();
    }
}
