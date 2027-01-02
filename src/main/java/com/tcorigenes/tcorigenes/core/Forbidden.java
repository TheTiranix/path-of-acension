// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Dos nombres que no hay que escribir, ni en el chat ni en el buscador de objetos. A los 33 segundos alguien contesta, y borra al que lo hizo. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Forbidden {
    public static final List<String> NAMES = List.of("xinjher", "tthempo");
    private static final int SILENCE = 660, BETWEEN = 55, LINES = 4, SPEAKS = SILENCE + BETWEEN * LINES, CAST = 90;
    private static final float ERASED = 100000.0F;
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "nonexistence"));

    private record Summons(int name, long since) {
    }

    private static final Map<UUID, Summons> WAITING = new HashMap<>();

    private Forbidden() {
    }

    /** El indice del nombre que hay en ese texto, o -1. */
    public static int find(String text) {
        String low = text.toLowerCase(Locale.ROOT);
        for (int i = 0; i < NAMES.size(); i++) {
            if (low.contains(NAMES.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        int name = find(event.getRawText());
        if (name >= 0) {
            call(event.getPlayer(), name);
        }
    }

    /** El buscador es del cliente: el aviso llega por ForbiddenPacket. */
    public static void call(ServerPlayer player, int name) {
        if (name >= 0 && name < NAMES.size() && !player.isSpectator()) {
            WAITING.putIfAbsent(player.getUUID(), new Summons(name, player.level().getGameTime()));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (WAITING.isEmpty() || event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Summons summons = WAITING.get(player.getUUID());
        if (summons == null) {
            return;
        }
        int time = (int) (player.level().getGameTime() - summons.since);
        if (time < 0 || !player.isAlive()) {
            WAITING.remove(player.getUUID());
        } else if (time >= SILENCE && time < SPEAKS && (time - SILENCE) % BETWEEN == 0) {
            speak(player, summons.name, (time - SILENCE) / BETWEEN);
        } else if (time >= SPEAKS) {
            cast(player, summons.name, time - SPEAKS);
            if (time >= SPEAKS + CAST) {
                WAITING.remove(player.getUUID());
                erase(player, summons.name);
            }
        }
    }

    /** La voz: lo oyen y lo leen todos los que esten cerca. */
    private static void speak(ServerPlayer player, int name, int line) {
        ServerLevel level = player.serverLevel();
        Component said = Component.translatable("pa.prohibido." + NAMES.get(name) + "." + line).withStyle(name == 0 ? ChatFormatting.AQUA : ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD);
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(player) < 64.0 * 64.0) {
                near.sendSystemMessage(said);
            }
        }
        sound(level, player.position(), SoundEvents.WARDEN_LISTENING_ANGRY, 3.0F, 0.5F);
        sound(level, player.position(), name == 0 ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.ELDER_GUARDIAN_CURSE, 1.4F, 0.5F + line * 0.05F);
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, BETWEEN * 2 + 40, 0, false, false, false));
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** De 0 a 1 se va cerrando sobre el. */
    private static void cast(ServerPlayer player, int name, int time) {
        ServerLevel level = player.serverLevel();
        RandomSource random = level.random;
        Vec3 at = player.position();
        float near = Math.min(1.0F, time / (float) CAST);
        player.setDeltaMovement(0.0, name == 1 && near < 0.9F ? 0.045 : 0.0, 0.0); // no lo suelta
        player.hurtMarked = true;
        player.resetFallDistance();
        if (name == 0) {
            double wide = 14.0 * (1.0 - near) + 0.6;
            for (int i = 0; i < 46; i++) { // una jaula de arcos que gira y se cierra
                double turn = i * Math.PI * 2 / 46 + time * 0.22, up = (i % 8) * 0.9 * (1.0 - near * 0.4);
                level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, true, at.x + Math.cos(turn) * wide, at.y + up, at.z + Math.sin(turn) * wide, 2, 0.1, 0.25, 0.1, 0.35);
            }
            for (int i = 0; i < 10; i++) { // lo que baja del cielo
                level.sendParticles(player, ParticleTypes.END_ROD, true, at.x + random.nextGaussian() * 0.3, at.y + 30.0 * (1.0 - near) + random.nextDouble() * 12.0, at.z + random.nextGaussian() * 0.3, 1, 0.0, 0.0, 0.0, 0.0);
            }
            if (time % Math.max(2, 10 - time / 10) == 0) {
                double turn = time * 0.9;
                strike(level, at.add(Math.cos(turn) * (wide + 1.0), 0.0, Math.sin(turn) * (wide + 1.0)));
                sound(level, at, SoundEvents.TRIDENT_THUNDER, 2.0F, 1.2F + near * 0.6F);
            }
        } else {
            double wide = 9.0 * (1.0 - near) + 0.5;
            for (int i = 0; i < 60; i++) { // todo lo de alrededor cae hacia adentro
                double turn = random.nextDouble() * Math.PI * 2, tilt = Math.acos(2.0 * random.nextDouble() - 1.0);
                Vec3 way = new Vec3(Math.sin(tilt) * Math.cos(turn), Math.cos(tilt), Math.sin(tilt) * Math.sin(turn));
                Vec3 from = at.add(0.0, 1.0, 0.0).add(way.scale(wide));
                ParticleOptions mote = i % 5 == 0 ? ParticleTypes.SCULK_SOUL : i % 2 == 0 ? ParticleTypes.SQUID_INK : ParticleTypes.REVERSE_PORTAL;
                level.sendParticles(player, mote, true, from.x, from.y, from.z, 0, -way.x, -way.y, -way.z, 0.45);
            }
            for (int i = 0; i < 8; i++) { // brazos que suben del suelo
                double turn = i * Math.PI / 4 + Math.sin(time * 0.1 + i) * 0.4, reach = wide * 0.7 + 0.8;
                for (int j = 0; j < 9; j++) {
                    double t = j / 8.0, bend = reach * (1.0 - t * t * near);
                    level.sendParticles(player, ParticleTypes.SCULK_CHARGE_POP, true, at.x + Math.cos(turn + t * 0.8) * bend, at.y + t * 3.4, at.z + Math.sin(turn + t * 0.8) * bend, 1, 0.05, 0.05, 0.05, 0.0);
                }
            }
            if (time % 18 == 0) {
                sound(level, at, SoundEvents.WARDEN_HEARTBEAT, 4.0F, 0.5F + near * 0.7F);
                sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.5F + near * 0.3F);
            }
        }
    }

    private static void strike(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    private static void erase(ServerPlayer player, int name) {
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position();
        if (name == 0) {
            for (int i = 0; i < 14; i++) {
                double turn = i * Math.PI * 2 / 13;
                strike(level, i == 13 ? at : at.add(Math.cos(turn) * 2.5, 0.0, Math.sin(turn) * 2.5));
            }
            level.sendParticles(player, ParticleTypes.FLASH, true, at.x, at.y + 1.0, at.z, 6, 0.6, 0.8, 0.6, 0.0);
            level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, true, at.x, at.y + 1.0, at.z, 500, 1.2, 2.5, 1.2, 1.6);
            sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 10.0F, 0.5F);
            sound(level, at, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.6F);
        } else {
            level.sendParticles(player, ParticleTypes.SONIC_BOOM, true, at.x, at.y + 1.0, at.z, 12, 1.0, 1.4, 1.0, 0.0);
            level.sendParticles(player, ParticleTypes.SQUID_INK, true, at.x, at.y + 1.0, at.z, 400, 0.4, 0.8, 0.4, 0.6);
            level.sendParticles(player, ParticleTypes.SCULK_SOUL, true, at.x, at.y + 1.0, at.z, 160, 1.0, 1.4, 1.0, 0.25);
            sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 6.0F, 0.5F);
            sound(level, at, SoundEvents.ENDER_DRAGON_DEATH, 1.0F, 0.5F);
        }
        player.invulnerableTime = 0;
        player.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)), ERASED);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WAITING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        WAITING.clear();
    }
}
