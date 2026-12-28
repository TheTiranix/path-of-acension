// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.core.Stealth;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket;
import com.tcorigenes.tcorigenes.playerclass.PlayerClass;
import com.tcorigenes.tcorigenes.playerclass.capability.PlayerClassProvider;
import com.tudominio.elementaldamage.ModAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * La alarma de un cofre secreto o de un soporte de armadura: antes de sonar deja un momento para frenarla (SkillCheckScreen). Si suena, suena en toda la
 * ciudad, y los guardias y los valientes salen a buscar al ladron aunque no lo hayan visto; de a uno, y recien cuando se arman.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Alarm {
    private static final int LASTS = 700;
    private static final double REACH = 120.0;
    /** Lo que suena de mas por cada intento de robo mientras suena. */
    private static final int LONGER = 300;
    /** Cuanto tarda en salir el primer guardia, y cuanto hay entre uno y otro. */
    private static final int MUSTER = 140;
    private static final int GAP = 10;
    /** Otra alarma del mismo ladron a menos de esto es la misma. */
    private static final double SAME = 48.0;
    /** Un cofre recien se esta abriendo: la pantalla del cofre va primero. */
    private static final int BLINK = 8;
    private static final int PATIENCE = 400;

    private static final List<Alarm> RINGING = new ArrayList<>();
    private static final Map<UUID, Fuse> FUSES = new HashMap<>();

    /** Una alarma por sonar, mientras el ladron intenta frenarla. */
    private record Fuse(ServerPlayer thief, BlockPos pos, Kingdom kingdom, long since) {
    }

    private final ServerLevel level;
    private final BlockPos pos;
    private final Kingdom kingdom;
    private final ServerPlayer thief;
    private final List<FactionNpcEntity> called;
    private int ticks;
    private int lasts = LASTS;
    private int sent;

    private Alarm(ServerPlayer thief, BlockPos pos, Kingdom kingdom) {
        this.level = thief.serverLevel();
        this.pos = pos.immutable();
        this.kingdom = kingdom;
        this.thief = thief;
        called = new ArrayList<>(level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(pos).inflate(REACH), n -> n.isAlive() && n.getKingdom() == kingdom && n.mind().fights()));
        called.sort(Comparator.comparingDouble(n -> n.distanceToSqr(thief)));
    }

    static void ring(ServerPlayer thief, BlockPos pos, Kingdom kingdom) {
        if (thief.isCreative() || thief.isSpectator() || prolong(thief, pos) || FUSES.containsKey(thief.getUUID())) {
            return;
        }
        if (thief.getRandom().nextDouble() < Stealth.quiet(thief)) {
            thief.displayClientMessage(Component.translatable("pa.alarma.evitada").withStyle(ChatFormatting.GREEN), true);
            return;
        }
        FUSES.put(thief.getUUID(), new Fuse(thief, pos.immutable(), kingdom, thief.level().getGameTime()));
    }

    /** Si ya suena por ese ladron, suena mas tiempo. */
    static boolean prolong(ServerPlayer thief, BlockPos pos) {
        for (Alarm alarm : RINGING) {
            if (alarm.thief == thief && alarm.pos.closerThan(pos, SAME)) {
                alarm.lasts += LONGER;
                alarm.called.subList(0, alarm.sent).forEach(n -> n.mind().keepAlarmed(alarm.lasts - alarm.ticks));
                return true;
            }
        }
        return false;
    }

    /** El ladron termino de pelearse con el mecanismo (SkillCheckPacket). */
    public static void answer(ServerPlayer thief, boolean stopped) {
        Fuse fuse = FUSES.remove(thief.getUUID());
        if (fuse == null) {
            return;
        }
        if (stopped) {
            thief.displayClientMessage(Component.translatable("pa.alarma.frenada").withStyle(ChatFormatting.GREEN), true);
            thief.level().playSound(null, fuse.pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.6F);
        } else if (thief.isAlive()) {
            sound(thief, fuse.pos, fuse.kingdom);
        }
    }

    private static void sound(ServerPlayer thief, BlockPos pos, Kingdom kingdom) {
        RINGING.add(new Alarm(thief, pos, kingdom));
        thief.displayClientMessage(Component.translatable("pa.alarma.suena").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
        Reputation.report(thief, kingdom, Crime.THEFT, thief.level().getGameTime());
    }

    private boolean tick() {
        if (ticks % 7 == 0) {
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 9.0F, ticks % 14 == 0 ? 0.75F : 1.05F);
            level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 3, 0.5, 0.3, 0.5, 1.0);
        }
        if (ticks % 140 == 0) {
            level.playSound(null, pos, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 60.0F, 1.0F);
        }
        if (sent < called.size() && ticks >= MUSTER + sent * GAP) {
            called.get(sent++).mind().raise(thief, lasts - ticks);
        }
        return ++ticks < lasts && thief.isAlive() && !thief.isRemoved() && thief.level() == level;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!RINGING.isEmpty()) {
            RINGING.removeIf(alarm -> alarm.level == event.level && !alarm.tick());
        }
        for (Fuse fuse : FUSES.isEmpty() ? List.<Fuse>of() : List.copyOf(FUSES.values())) {
            long age = event.level.getGameTime() - fuse.since;
            if (fuse.thief.level() != event.level && fuse.thief.isAlive() && !fuse.thief.hasDisconnected()) {
                continue;
            }
            if (age == BLINK) {
                Networking.sendToPlayer(fuse.thief, new SkillCheckPacket(steadiness(fuse.thief)));
            } else if (age > PATIENCE || fuse.thief.hasDisconnected() || !fuse.thief.isAlive()) {
                answer(fuse.thief, false);
            }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        RINGING.clear();
        FUSES.clear();
    }

    /** Que tan firme tiene el pulso, de 0 (casi imposible) a 1: el arquero ya arranca en la mitad; suman el sigilo, la suerte y la probabilidad de critico. */
    private static float steadiness(ServerPlayer thief) {
        boolean archer = thief.getCapability(PlayerClassProvider.PLAYER_CLASS_CAPABILITY).map(data -> data.getPlayerClass() == PlayerClass.ARQUERO).orElse(false);
        double crit = thief.getAttribute(ModAttributes.CRIT_CHANCE.get()) == null ? 0.0 : thief.getAttributeValue(ModAttributes.CRIT_CHANCE.get());
        return (float) Math.min(1.0, (archer ? 0.5 : 0.0) + Stealth.steady(thief) + 0.08 * Math.max(0.0, thief.getLuck()) + 0.5 * crit);
    }
}
