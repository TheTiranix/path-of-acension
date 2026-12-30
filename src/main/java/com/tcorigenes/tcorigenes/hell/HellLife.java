// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.heaven.HeavenEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;

/** Quien anda por el Infierno alrededor de cada jugador: condenados de a grupos y los demonios que los cuidan. */
final class HellLife {
    private HellLife() {
    }

    static void tick(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || arena(player.getX(), player.getZ())) {
                continue;
            }
            HellShape.Zone zone = HellShape.zone(player.getBlockX(), player.getBlockY(), player.getBlockZ());
            boolean wild = HellWastes.wild(player.getX(), player.getZ()) > 0.5, inside = zone == HellShape.Zone.FLESH && !wild;
            if (count(level, player, AlmaEntity.class) < (zone == HellShape.Zone.FIRE ? 6 : 18)) {
                souls(level, player.blockPosition());
            }
            int[] fell = HellWastes.landing();
            boolean landing = Math.hypot(player.getX() - fell[0], player.getZ() - fell[1]) < 45.0; // donde se cae, un respiro
            if (peaceful || landing) {
                continue;
            }
            if (count(level, player, MalebrancheEntity.class) < (inside ? 2 : wild ? 4 : 3)) {
                spawn(level, ModEntityTypes.MALEBRANCHE.get(), HeavenEvents.spot(level, player.blockPosition(), 24, 46, ModEntityTypes.MALEBRANCHE.get()));
            }
            if (!inside && zone != HellShape.Zone.FROST && count(level, player, DiablilloEntity.class) < (zone == HellShape.Zone.FIRE ? 5 : 3)) {
                BlockPos at = HeavenEvents.spot(level, player.blockPosition(), 24, 46, ModEntityTypes.DIABLILLO.get());
                spawn(level, ModEntityTypes.DIABLILLO.get(), at == null ? null : at.above(4));
            }
        }
    }

    /** Las arenas de los guardianes y el craneo quedan para ellos. */
    private static boolean arena(double x, double z) {
        return HellEvents.POSTS.stream().anyMatch(post -> Math.hypot(x - post.at().x, z - post.at().z) < post.reach()) || Math.hypot(x, z - HellShape.SOCKET_Z) < 95.0;
    }

    private static int count(ServerLevel level, ServerPlayer player, Class<? extends Mob> kind) {
        return level.getEntitiesOfClass(kind, player.getBoundingBox().inflate(56.0)).size();
    }

    private static void souls(ServerLevel level, BlockPos around) {
        RandomSource random = level.getRandom();
        EntityType<AlmaEntity> type = ModEntityTypes.ALMA.get();
        BlockPos center = HeavenEvents.spot(level, around, 14, 44, type);
        if (center == null || arena(center.getX(), center.getZ())) {
            return;
        }
        int pena = random.nextInt(6);
        float heading = random.nextFloat() * 6.28F;
        boolean row = pena == 4; // los que caminan van en fila
        for (int i = 0, many = (row ? 5 : 2) + random.nextInt(4); i < many; i++) {
            BlockPos at = i == 0 ? center : row ? HeavenEvents.floor(level, center.getX() - (int) (Math.cos(heading) * 2.4 * i), center.getY(), center.getZ() - (int) (Math.sin(heading) * 2.4 * i), type)
                    : HeavenEvents.spot(level, center, 2, 6, type);
            if (spawn(level, type, at) instanceof AlmaEntity soul) {
                soul.suffer(row || random.nextInt(3) > 0 ? pena : random.nextInt(6));
                soul.heading = heading;
                soul.setYRot(random.nextFloat() * 360.0F);
                soul.yBodyRot = soul.getYRot();
            }
        }
    }

    private static Mob spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos at) {
        return at == null ? null : type.spawn(level, at, MobSpawnType.EVENT);
    }
}
