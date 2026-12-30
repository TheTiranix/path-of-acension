// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Como se entra al Infierno y como se sale.
 * Entrar: Pater destierra al que lo profana. Es el mismo rito del Cielo hecho al reves: la Memoria del Cielo en su altar, entre columnas de piedra
 * negra con magma encima. Cae el rayo y el que estaba ahi cae al pie del cadaver de Deiros, como cayo el.
 * Salir: trepando la lanza con la que Pater lo clavo. Lo unico que toca los dos mundos es la empuñadura.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class HellGate {
    private static final int DOOM_TICKS = 80, CLIMB_TICKS = 60;
    private static final String CLIMB_KEY = "pa_hell_climb";
    private static final Set<Block> BLACK = Set.of(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE);
    private static final Map<BlockPos, Long> DOOMED = new HashMap<>();

    private HellGate() {
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DOOMED.clear();
    }

    // ------------------------------------------------------------------ entrar

    /** null si el lugar no esta profanado: entonces la ofrenda es para subir al Cielo. */
    public static InteractionResult offer(ServerPlayer player, ServerLevel level, BlockPos altar) {
        if (level.dimension() != Level.OVERWORLD || !level.canSeeSky(altar.above())) {
            return null;
        }
        for (int x = -3; x <= 3; x += 6) {
            for (int z = -3; z <= 3; z += 6) {
                for (int y = 0; y <= 3; y++) {
                    Block block = level.getBlockState(altar.offset(x, y, z)).getBlock();
                    if (y < 3 ? !BLACK.contains(block) : block != Blocks.MAGMA_BLOCK) {
                        return null;
                    }
                }
            }
        }
        if (DOOMED.putIfAbsent(altar.immutable(), level.getGameTime() + DOOM_TICKS) == null) {
            level.playSound(null, altar, SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 2.0F, 0.5F);
            for (ServerPlayer guilty : HeavenGate.inside(level, altar)) {
                guilty.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DOOM_TICKS + 60, 0, false, false));
                guilty.displayClientMessage(Component.translatable("tcorigenes.hell.doom"), false);
            }
        }
        return InteractionResult.CONSUME;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || DOOMED.isEmpty() || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        DOOMED.entrySet().removeIf(entry -> {
            BlockPos altar = entry.getKey();
            long left = entry.getValue() - level.getGameTime();
            if (left > 0 && left % 18 == 0) { // un rayo por columna, y el ultimo para el que profano
                int pillar = (int) (left / 18) % 4;
                HeavenGate.strike(level, altar.offset(pillar < 2 ? -3 : 3, 4, pillar % 2 == 0 ? -3 : 3), true);
            }
            level.sendParticles(ParticleTypes.LARGE_SMOKE, altar.getX() + 0.5, altar.getY() + 0.5, altar.getZ() + 0.5, 8, 2.5, 0.3, 2.5, 0.01);
            if (left > 0) {
                return false;
            }
            HeavenGate.strike(level, altar, true);
            for (ServerPlayer guilty : HeavenGate.inside(level, altar)) {
                arrive(guilty);
            }
            return true;
        });
    }

    /** Cae desde lo alto, a los pies del cadaver. Devuelve false si la dimension no existe en este mundo. */
    public static boolean arrive(ServerPlayer player) {
        ServerLevel hell = player.server.getLevel(DimensionTravelCommand.HELL);
        if (hell == null) {
            return false;
        }
        HeavenGate.remember(player);
        player.stopRiding();
        int[] at = HellWastes.landing();
        HeavenGate.plunge(player, hell, at[0] + 0.5, at[1] + 0.5);
        player.displayClientMessage(Component.translatable("tcorigenes.hell.fall"), true);
        return true;
    }

    // ------------------------------------------------------------------ salir

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.level().dimension() != DimensionTravelCommand.HELL) {
            return;
        }
        boolean top = player.isAlive() && !player.isSpectator() && player.getY() >= HellShape.LANCE_TOP && Math.hypot(player.getX(), player.getZ()) < 23.0;
        int climb = player.getPersistentData().getInt(CLIMB_KEY);
        if (!top) {
            if (climb > 0) {
                player.getPersistentData().remove(CLIMB_KEY);
            }
            return;
        }
        ServerLevel hell = player.serverLevel();
        if (climb == 0) {
            player.displayClientMessage(Component.translatable("tcorigenes.hell.climb"), true);
            hell.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 0.6F);
        }
        for (int i = 0; i < 12; i += 2) {
            hell.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + i, player.getZ(), 1, 0.4, 0.8, 0.4, 0.02);
        }
        player.getPersistentData().putInt(CLIMB_KEY, climb + 1);
        if (climb >= CLIMB_TICKS) {
            player.getPersistentData().remove(CLIMB_KEY);
            ServerLevel world = player.server.overworld();
            BlockPos to = HeavenGate.wayBack(player);
            world.getChunk(to); // getHeight no carga el chunk
            int ground = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to.getX(), to.getZ());
            boolean free = world.noCollision(player.getType().getAABB(to.getX() + 0.5, to.getY(), to.getZ() + 0.5));
            player.stopRiding();
            player.resetFallDistance();
            player.teleportTo(world, to.getX() + 0.5, free ? to.getY() : ground, to.getZ() + 0.5, player.getYRot(), player.getXRot());
            world.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 0.6F);
        }
    }
}
