// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** La llegada a las cuatro dimensiones nuevas. Por ahora solo con comando; la entrada de verdad viene con la jugabilidad. */
public final class RealmGate {
    private RealmGate() {
    }

    private static final ResourceKey<Level> PRIMAL_CAVES = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", "primal_caves"));
    /** Lo que tiene que haber de aire encima para que sea una cueva y no un tunel. */
    private static final int CAVERN = 9;

    /** A Primal Caves, los biomas de Alex's Caves: en el suelo de la caverna mas grande que haya cerca del centro; si no hay ninguna, arriba. */
    public static boolean descend(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(PRIMAL_CAVES);
        if (level == null) {
            return false;
        }
        BlockPos best = null;
        int most = CAVERN - 1;
        for (int i = 0; i < 49 && most < CAVERN * 2; i++) { // de adentro hacia afuera
            double far = Math.sqrt(i) * 32.0;
            int x = (int) (far * Math.cos(i * 2.4)), z = (int) (far * Math.sin(i * 2.4));
            LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
            int open = 0;
            for (BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, 45, z); at.getY() > level.getMinBuildHeight() + 6; at.move(0, -1, 0)) {
                BlockState state = chunk.getBlockState(at);
                if (state.isAir()) {
                    open++;
                    continue;
                }
                if (open > most && state.isFaceSturdy(level, at, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK)) {
                    most = open;
                    best = at.above().immutable();
                }
                open = 0;
            }
        }
        if (best == null) {
            best = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.ZERO);
        }
        HeavenGate.remember(player);
        send(player, level, best);
        return true;
    }

    /** De vuelta al mundo de siempre, donde estaba antes de irse. */
    public static void goHome(ServerPlayer player) {
        ServerLevel world = player.server.overworld();
        BlockPos to = HeavenGate.wayBack(player);
        world.getChunk(to);
        if (!world.noCollision(player.getType().getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(to))) || !world.getFluidState(to).isEmpty()) {
            to = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to); // taparon el lugar
        }
        send(player, world, to);
    }

    private static void send(ServerPlayer player, ServerLevel level, BlockPos to) {
        player.stopRiding();
        player.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, player.getYRot(), 0.0F);
        player.resetFallDistance();
    }

    /** Aparece en suelo seco y a cielo abierto, lo mas cerca posible del centro. En el mar negro es una isla. */
    public static boolean arrive(ServerPlayer player, String name) {
        ServerLevel level = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", name)));
        if (level == null) {
            return false;
        }
        Realm realm = Realm.of(name);
        for (int ring = 0; ring < 260; ring++) {
            for (int i = 0; i < Math.max(1, ring * 6); i++) {
                double a = i * Math.PI * 2 / Math.max(1, ring * 6);
                int x = (int) (ring * 12 * Math.cos(a)), z = (int) (ring * 12 * Math.sin(a));
                if (realm.top(x, z) < realm.sea() + 2) {
                    continue;
                }
                level.getChunk(x >> 4, z >> 4);
                BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
                if (Math.abs(at.getY() - realm.top(x, z)) > 2 || !level.getFluidState(at.below()).isEmpty()) {
                    continue; // arriba de una obra o en un charco
                }
                HeavenGate.remember(player);
                send(player, level, new BlockPos(x, at.getY(), z));
                return true;
            }
        }
        return false;
    }
}
