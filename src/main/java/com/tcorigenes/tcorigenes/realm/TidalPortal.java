// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.RegistryObject;

/** El portal a Tidal Ossuary: el marco de pizarra reforzada que hay en el medio de cada ciudad antigua, encendido con el Ojo del Abismo. Del otro lado queda uno chico para volver. */
public final class TidalPortal {
    /** El hueco de una ciudad antigua tiene 120 casillas; el de vuelta, 12. */
    private static final int LEAST = 6, MOST = 260;
    private static final String REALM = "tidal_ossuary";

    public static final RegistryObject<Block> PORTAL = ModBlocks.BLOCKS.register("tidal_portal", () -> new Veil(BlockBehaviour.Properties.copy(Blocks.NETHER_PORTAL)));

    private TidalPortal() {
    }

    /** Solo para que se carguen los registros de arriba. */
    public static void register() {
    }

    private static final class Veil extends PrimalPortal.Gate {
        private Veil(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean isFrame(BlockState state) {
            return isStone(state);
        }

        @Override
        protected void cross(ServerPlayer player) {
            TidalPortal.cross(player);
        }

        @Override
        protected ParticleOptions mote() {
            return ParticleTypes.SCULK_SOUL;
        }
    }

    static boolean isStone(BlockState state) {
        return state.is(Blocks.REINFORCED_DEEPSLATE);
    }

    /** false si ahi no hay un marco entero, o ya esta encendido. */
    static boolean light(ServerLevel level, BlockPos frame) {
        return PrimalPortal.light(level, frame, PORTAL.get(), TidalPortal::isStone, LEAST, MOST) != null;
    }

    private static void cross(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            RealmGate.goHome(player);
        } else if (RealmGate.arrive(player, REALM)) {
            wayBack(player.serverLevel(), player.blockPosition());
        }
    }

    private static void wayBack(ServerLevel level, BlockPos arrival) {
        for (BlockPos at : BlockPos.betweenClosed(arrival.offset(-10, -4, -10), arrival.offset(10, 8, 10))) {
            if (level.getBlockState(at).is(PORTAL.get())) {
                return;
            }
        }
        for (int u = -2; u <= 2; u++) {
            for (int y = 0; y <= 5; y++) {
                for (int w = -1; w <= 1; w++) {
                    boolean edge = Math.abs(u) == 2 || y == 0 || y == 5;
                    level.setBlock(arrival.offset(u, y - 1, w - 5), (w == 0 && edge ? Blocks.REINFORCED_DEEPSLATE : y == 0 ? Blocks.SCULK : Blocks.AIR).defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (int u = -2; u <= 2; u++) { // que no quede en el aire
            for (BlockPos at = arrival.offset(u, -2, -5); level.getBlockState(at).canBeReplaced() && at.getY() > arrival.getY() - 12; at = at.relative(Direction.DOWN)) {
                level.setBlock(at, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        light(level, arrival.offset(0, -1, -5));
    }
}
