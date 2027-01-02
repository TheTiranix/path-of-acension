// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.boss.GodProp;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Golpear cuando llega un proyectil lo devuelve para donde se esta mirando, y pasa a ser del que lo devolvio. Vale durante lo que dura el golpe, desde que se aprieta o, con el boton mantenido, desde
 * que sale cada uno (client.ImpulseKey). Una flecha cruza el largo de un brazo en un tick: la que llega a tocar al jugador en ese rato tambien cuenta.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Deflect {
    private static final int WINDOW = 9, PAUSE = 11;
    private static final double REACH = 4.5, FACING = 0.25;
    private static final Map<UUID, Integer> SWUNG = new HashMap<>();

    private Deflect() {
    }

    /** Dio un golpe (SwingPacket). */
    public static void swing(ServerPlayer player) {
        if (player.isAlive() && !player.isSpectator() && player.tickCount - SWUNG.getOrDefault(player.getUUID(), -PAUSE) >= PAUSE) {
            SWUNG.put(player.getUUID(), player.tickCount);
        }
    }

    private static boolean isSwinging(ServerPlayer player) {
        int since = player.tickCount - SWUNG.getOrDefault(player.getUUID(), -PAUSE);
        return since >= 0 && since <= WINDOW;
    }

    /** Ajeno, y viene de adelante. */
    private static boolean catches(ServerPlayer player, Entity what) {
        if (!(what instanceof Projectile shot) || !shot.isAlive() || shot.getOwner() == player || shot instanceof GodProp || shot.getDeltaMovement().lengthSqr() < 0.01) {
            return false;
        }
        Vec3 way = shot.getDeltaMovement(), to = shot.getBoundingBox().getCenter().subtract(player.getEyePosition());
        return way.dot(to) < 0.0 && way.normalize().reverse().dot(player.getLookAngle()) > FACING;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (SWUNG.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !isSwinging(player)) {
            return;
        }
        for (Projectile shot : player.level().getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(REACH), one -> catches(player, one))) {
            send(player, shot);
        }
    }

    /** Antes que nadie: le estaba por pegar. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onImpact(ProjectileImpactEvent event) {
        if (!SWUNG.isEmpty() && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer player && isSwinging(player) && catches(player, event.getProjectile())) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            send(player, event.getProjectile());
        }
    }

    private static void send(ServerPlayer player, Projectile shot) {
        Vec3 way = player.getLookAngle().scale(Math.max(0.8, shot.getDeltaMovement().length()));
        shot.setOwner(player);
        shot.setDeltaMovement(way);
        if (shot instanceof AbstractHurtingProjectile ball) { // estas aceleran solas para donde iban
            ball.xPower = way.x * 0.1;
            ball.yPower = way.y * 0.1;
            ball.zPower = way.z * 0.1;
        }
        if (shot instanceof AbstractArrow arrow) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CRIT, shot.getX(), shot.getY(), shot.getZ(), 12, 0.15, 0.15, 0.15, 0.4);
        level.playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.5F);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SWUNG.remove(event.getEntity().getUUID());
    }
}
