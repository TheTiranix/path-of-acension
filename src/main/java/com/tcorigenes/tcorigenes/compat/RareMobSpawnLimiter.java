// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.compat;

import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Clown Head / The Thinkers (scary_mobs) y Beholder (Alex's Caves) spawnean demasiado seguido a
 * pedido; ninguno de esos mods expone un config de spawn rate para bajarlo, asi que se hace aca:
 * se deja pasar solo un 5% de sus spawns NATURALES (spawn eggs, /summon, etc. no se tocan).
 * Los mutantes de Mutant Monsters, recien lejos del punto de aparicion del mundo.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class RareMobSpawnLimiter {
    private static final double ALLOWED_FRACTION = 0.05;
    private static final double MUTANTS_FROM = 3000.0;
    private static final Set<String> LIMITED_ENTITIES = Set.of(
            "scary_mobs:clown_head",
            "scary_mobs:the_thinkers",
            "alexscaves:beholder_eye"
    );

    /** Los que no van en el modpack: ni naturales, ni con huevo, ni los que ya estaban en el mundo. */
    private static final ResourceLocation VOID_DRAGON = ResourceLocation.parse("panascraftrpgmod:void_dragon");

    private RareMobSpawnLimiter() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (VOID_DRAGON.equals(ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        if (id == null) {
            return;
        }
        boolean rare = event.getSpawnType() == MobSpawnType.NATURAL && LIMITED_ENTITIES.contains(id.toString())
                && event.getLevel().getRandom().nextDouble() >= ALLOWED_FRACTION;
        if (rare || id.getNamespace().equals("mutantmonsters") && nearSpawn(event.getLevel().getLevel(), event.getX(), event.getZ())) {
            event.setSpawnCancelled(true);
        }
    }

    /** En el Nether cada bloque cuenta por ocho, como en los portales. */
    private static boolean nearSpawn(ServerLevel level, double x, double z) {
        double scale = level.dimensionType().coordinateScale();
        BlockPos spawn = level.getServer().overworld().getSharedSpawnPos();
        return Math.hypot(x * scale - spawn.getX(), z * scale - spawn.getZ()) < MUTANTS_FROM;
    }
}
