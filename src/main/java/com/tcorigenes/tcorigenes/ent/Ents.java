// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ent;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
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
    /** Uno de cada tantos pedazos de mapa nuevos, si ahi hay un arbol que sirva. */
    private static final int RARE = 45;
    private static final int PER_SECOND = 4, WAITING = 200;
    private static final Deque<ChunkPos> NEW = new ArrayDeque<>();

    private Ents() {
    }

    // ---------------------------------------------------------------- donde duermen

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && level.random.nextInt(RARE) == 0) {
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

    private static void settle(ServerLevel level, ChunkPos chunk) {
        int start = level.random.nextInt(256);
        for (int i = 0; i < 256; i++) { // todas las columnas, salteadas para que no gane siempre el arbol de la misma esquina
            int column = start + i * 97 & 255;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, chunk.getBlockAt(column & 15, 0, column >> 4)).below();
            if (!level.getBlockState(at).is(BlockTags.LOGS)) {
                continue;
            }
            while (level.getBlockState(at).is(BlockTags.LOGS)) {
                at = at.below();
            }
            if (level.getBlockState(at).is(BlockTags.DIRT) && sleep(level, at.above())) {
                return;
            }
        }
    }

    /** Pone un ent dormido en el arbol que tiene ahi el pie. */
    public static boolean sleep(ServerLevel level, BlockPos foot) {
        List<BlockPos> tree = EntEntity.treeAt(level, foot);
        EntEntity ent = tree == null ? null : ModEntityTypes.ENT.get().create(level);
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
        for (EntEntity ent : level.getEntitiesOfClass(EntEntity.class, new AABB(pos).inflate(4.0, 12.0, 4.0), EntEntity::isAsleep)) {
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
    }
}
