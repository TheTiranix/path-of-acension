// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.Util;
import com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Cache cliente del estado visual de las habilidades raciales de los jugadores cercanos (ver RacialStateSyncPacket). */
public final class ClientRacialState {
    /** Quien reza, y desde cuando (en milisegundos). */
    private static final Map<Integer, Long> PRAYING = new HashMap<>();
    private static final Set<Integer> PULLING = new HashSet<>();
    private static final Map<Integer, BlockState> HELD = new HashMap<>();

    private ClientRacialState() {
    }

    public static void apply(int entityId, int kind, int value) {
        if (kind == RacialStateSyncPacket.KIND_PRAYING) {
            if (value != 0) {
                PRAYING.put(entityId, Util.getMillis());
            } else {
                PRAYING.remove(entityId);
            }
        } else if (kind == RacialStateSyncPacket.KIND_PULLING) {
            if (value != 0) {
                PULLING.add(entityId);
            } else {
                PULLING.remove(entityId);
            }
        } else if (kind == RacialStateSyncPacket.KIND_HELD_BLOCK) {
            if (value == 0) {
                HELD.remove(entityId);
            } else {
                HELD.put(entityId, Block.stateById(value));
            }
        }
    }

    public static boolean isPraying(int entityId) {
        return PRAYING.containsKey(entityId);
    }

    /** De 0 a 1: cuanto lleva juntando las manos. */
    public static float joined(int entityId) {
        return Math.min(1.0F, (Util.getMillis() - PRAYING.getOrDefault(entityId, 0L)) / 450.0F);
    }

    /** Tironeando de un soporte de armadura (Stands). */
    public static boolean isPulling(int entityId) {
        return PULLING.contains(entityId);
    }

    /** De 0 a 1 y vuelta: cuanto va del tiron. */
    public static float pull(float time) {
        float wave = Mth.sin(time * 0.62F);
        return 0.5F + 0.5F * wave * Math.abs(wave);
    }

    public static BlockState heldBlock(int entityId) {
        return HELD.get(entityId);
    }
}
