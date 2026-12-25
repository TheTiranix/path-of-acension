// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

/** La llegada a las cuatro dimensiones nuevas. Por ahora solo con comando; la entrada de verdad viene con la jugabilidad. */
public final class RealmGate {
    private RealmGate() {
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
                player.stopRiding();
                player.teleportTo(level, x + 0.5, at.getY(), z + 0.5, player.getYRot(), 0.0F);
                player.resetFallDistance();
                return true;
            }
        }
        return false;
    }
}
