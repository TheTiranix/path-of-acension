// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.hell;

import com.tcorigenes.tcorigenes.command.DimensionTravelCommand;
import com.tcorigenes.tcorigenes.faction.ModEntityTypes;
import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Que guardianes vencio cada jugador (uno por uno: el que llega despues tiene su propia pelea) y cuando aparecen. */
@EventBusSubscriber(modid = "tcorigenes")
public final class HellEvents {
    public static final int CARONTE = 1;
    private static final String BEATEN_KEY = "pa_hell_beaten";
    private static final ResourceKey<DamageType> ACID = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("alexscaves", "acid"));

    private HellEvents() {
    }

    public static boolean beaten(Player player, int guardian) {
        return (HeavenGate.persisted(player).getInt(BEATEN_KEY) & guardian) != 0;
    }

    static void beat(Player player, int guardian) {
        HeavenGate.persisted(player).putInt(BEATEN_KEY, HeavenGate.persisted(player).getInt(BEATEN_KEY) | guardian);
    }

    /** Adentro del vientre, a menos de tantos bloques de la isla. */
    static boolean nearFerry(Player player, double distance) {
        return player.getY() > HellShape.LAKE - 25 && player.getY() < HellShape.LAKE + 70 && Math.hypot(player.getX(), player.getZ() - HellShape.FERRY_Z) < distance;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != DimensionTravelCommand.HELL || level.getGameTime() % 20 != 0
                || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !beaten(player, CARONTE) && nearFerry(player, 90.0)) {
                if (level.getEntities(ModEntityTypes.CARONTE.get(), caronte -> true).isEmpty()) {
                    CaronteEntity.spawn(level, ModEntityTypes.CARONTE.get());
                }
                return;
            }
        }
    }

    /** En la barca de Caronte nadie se quema ni se corroe, salvo que se lo haga alguien. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity().getVehicle() instanceof BarcaEntity && event.getSource().getEntity() == null
                && (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(ACID))) {
            event.setCanceled(true);
        }
    }
}
