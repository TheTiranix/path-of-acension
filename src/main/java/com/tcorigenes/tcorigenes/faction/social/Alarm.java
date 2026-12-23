// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

/** La alarma de un cofre secreto: suena en toda la ciudad, y los guardias y los valientes salen a buscar al que lo abrio aunque no lo hayan visto. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Alarm {
    private static final int LASTS = 700;
    private static final double REACH = 120.0;
    /** Cuantos se enteran por tick: de a muchos juntos, buscar camino traba el juego. */
    private static final int WAVE = 2;

    private static final List<Alarm> RINGING = new ArrayList<>();

    private final ServerLevel level;
    private final BlockPos pos;
    private final Kingdom kingdom;
    private final ServerPlayer thief;
    private final List<FactionNpcEntity> called;
    private int ticks;

    private Alarm(ServerPlayer thief, BlockPos pos, Kingdom kingdom) {
        this.level = thief.serverLevel();
        this.pos = pos.immutable();
        this.kingdom = kingdom;
        this.thief = thief;
        called = new ArrayList<>(level.getEntitiesOfClass(FactionNpcEntity.class, new AABB(pos).inflate(REACH), n -> n.isAlive() && n.getKingdom() == kingdom && n.mind().fights()));
        called.sort(Comparator.comparingDouble(n -> n.distanceToSqr(thief)));
    }

    static void ring(ServerPlayer thief, BlockPos pos, Kingdom kingdom) {
        if (thief.isCreative() || thief.isSpectator() || RINGING.stream().anyMatch(a -> a.thief == thief && a.pos.equals(pos))) {
            return;
        }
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
        for (int i = ticks * WAVE; i < Math.min(called.size(), (ticks + 1) * WAVE); i++) {
            called.get(i).mind().raise(thief, LASTS - ticks);
        }
        return ++ticks < LASTS && thief.isAlive() && !thief.isRemoved() && thief.level() == level;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !RINGING.isEmpty()) {
            RINGING.removeIf(alarm -> alarm.level == event.level && !alarm.tick());
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        RINGING.clear();
    }
}
