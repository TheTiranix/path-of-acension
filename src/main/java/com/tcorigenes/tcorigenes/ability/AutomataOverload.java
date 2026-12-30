// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability;

import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import java.util.List;
import java.util.Comparator;
import com.tcorigenes.tcorigenes.core.Electrocution;
import com.tcorigenes.tcorigenes.core.AutomataBattery;
import com.tcorigenes.tcorigenes.attributes.OriginBonuses;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Habilidad racial del Autómata: 20s de +50% daño elemental de aire (el multiplicador real se
 * aplica en RacialElemental, que ya convierte un 10% del golpe en aire) a cambio de -35% de
 * velocidad de movimiento. Cooldown de 60s (se activa con la tecla J, ver ActivateRacialAbilityPacket).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class AutomataOverload {
    public static final int DURATION_TICKS = 20 * 20;
    public static final int COOLDOWN_TICKS = 20 * 60;
    private static final float ELEMENT_MULTIPLIER = 1.5F;
    private static final double ARC_REACH = 5.0;
    private static final int ARCS = 3, ARC_EVERY = 20;
    /** Lo que le cuesta a la bateria. */
    private static final float COST = 8.0F;

    /** UUID -> ticks restantes. */
    private static final Map<UUID, Integer> ACTIVE = new HashMap<>();

    private AutomataOverload() {
    }

    public static void start(ServerPlayer player) {
        ACTIVE.put(player.getUUID(), DURATION_TICKS);
        OriginBonuses.set(player, "overload", Attributes.MOVEMENT_SPEED, -0.35);
        AutomataBattery.add(player, -COST);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.5F);
    }

    private static void end(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        OriginBonuses.set(player, "overload", Attributes.MOVEMENT_SPEED, 0.0);
    }

    /** true mientras la sobrecarga esta activa (para el multiplicador de daño de aire y electrico, ver RacialElemental). */
    public static boolean isActive(Player player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static float elementMultiplier(Player player) {
        return isActive(player) ? ELEMENT_MULTIPLIER : 1.0F;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Integer remaining = ACTIVE.get(player.getUUID());
        if (remaining == null) {
            return;
        }
        remaining--;
        if (remaining <= 0 || !AutomataBattery.isAutomata(player)) {
            end(player);
            return;
        }
        ACTIVE.put(player.getUUID(), remaining);
        ServerLevel level = player.serverLevel();
        if (remaining % 10 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.4, 0.3, 0.4, 0.02);
        }
        if (remaining % 3 == 0) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.55), player.getZ(), 5, player.getBbWidth() * 0.4, player.getBbHeight() * 0.28, player.getBbWidth() * 0.4, 0.25);
        }
        if (remaining % ARC_EVERY == 0) {
            List<Mob> near = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(ARC_REACH), foe -> foe.isAlive() && (foe instanceof Enemy || foe.getTarget() == player) && player.hasLineOfSight(foe));
            near.sort(Comparator.comparingDouble(player::distanceToSqr));
            near.stream().limit(ARCS).forEach(foe -> Electrocution.arc(player, foe));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            end(player);
        }
    }
}
