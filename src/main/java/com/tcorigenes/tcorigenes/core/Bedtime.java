// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.progression.SkillTreeManager;
import com.tcorigenes.tcorigenes.checkpoint.CheckpointManager;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.BedPacket;
import com.tcorigenes.tcorigenes.networking.packet.BedPacket.Act;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * El orden de una noche: se acuesta (animacion), guarda, mira sus habilidades si aprieta la tecla y se duerme; a la mañana se despierta de a poco. Mientras tiene esas pantallas abiertas la noche lo espera: antes
 * pasaba igual, y el que se tomaba su tiempo se quedaba sin guardar. Lo que se ve, en client/BedScene.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Bedtime {
    /** Lo que tarda en acostarse, y el rato mas largo que lo espera la noche. */
    public static final int LIE_DOWN = 42;
    private static final int PATIENCE = 20 * 60 * 4;
    /** Con mas que esto dormido, se despierta; con menos, solo se arrepintio y se levanta. */
    private static final int ASLEEP = 100;
    private static final int THOUGHTS = 14, HUNGRY = 3, HURT = 3;
    private static final float SAYS = 0.45F;

    private static final class Night {
        private final BlockPos bed;
        private final Direction head;
        private int time;
        /** Tiene una pantalla abierta: hasta cuando se lo espera. */
        private int until = LIE_DOWN;

        private Night(BlockPos bed, Direction head) {
            this.bed = bed;
            this.head = head;
        }
    }

    private static final Map<UUID, Night> NIGHTS = new HashMap<>();

    private Bedtime() {
    }

    /** Se acaba de acostar en una cama. */
    public static void lieDown(ServerPlayer player) {
        BlockPos bed = player.getSleepingPos().orElse(null);
        Direction head = player.getBedOrientation();
        if (bed == null || head == null) {
            CheckpointManager.openCheckpointScreen(player); // una bolsa de dormir de otro mod: sin escena
            return;
        }
        NIGHTS.put(player.getUUID(), new Night(bed, head));
        Networking.sendToTrackingAndSelf(player, new BedPacket(player.getId(), Act.LIE_DOWN, bed, head, -1));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Night night = NIGHTS.get(player.getUUID());
        if (night == null || !player.isSleeping()) {
            return;
        }
        if (++night.time == LIE_DOWN) {
            night.until = LIE_DOWN + PATIENCE;
            if (!CheckpointManager.openCheckpointScreen(player)) {
                Networking.sendToPlayer(player, new BedPacket(player.getId(), Act.SKILLS, night.bed, night.head, -1));
            }
        }
        if (night.time < night.until && player.getSleepTimer() > 10) {
            ObfuscationReflectionHelper.setPrivateValue(Player.class, player, 10, "f_36110_"); // sleepCounter
        }
    }

    /** Abrio una pantalla acostado, y se lo espera, o las cerro todas. */
    public static void menus(ServerPlayer player, boolean open) {
        Night night = player == null ? null : NIGHTS.get(player.getUUID());
        if (night != null) {
            night.until = open ? night.time + PATIENCE : 0;
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Night night = NIGHTS.remove(player.getUUID());
        if (night == null || !player.isAlive()) {
            return;
        }
        boolean slept = player.getSleepTimer() >= ASLEEP || !event.updateLevel();
        if (slept) {
            SkillTreeManager.sleptOn(player);
        }
        Networking.sendToTrackingAndSelf(player, new BedPacket(player.getId(), player.hurtTime > 0 ? Act.CANCEL : slept ? Act.WAKE_UP : Act.GET_UP, night.bed, night.head, slept ? thought(player) : -1));
    }

    /** A veces, sentado en la cama, piensa algo en voz alta; si tiene hambre o esta lastimado, capaz que es de eso. */
    private static int thought(ServerPlayer player) {
        var random = player.getRandom();
        if (random.nextFloat() >= SAYS) {
            return -1;
        }
        if (player.getFoodData().getFoodLevel() <= 8 && random.nextBoolean()) {
            return THOUGHTS + random.nextInt(HUNGRY);
        }
        if (player.getHealth() < player.getMaxHealth() * 0.5F && random.nextBoolean()) {
            return THOUGHTS + HUNGRY + random.nextInt(HURT);
        }
        return random.nextInt(THOUGHTS);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0.0F && NIGHTS.containsKey(player.getUUID())) {
            Night night = NIGHTS.remove(player.getUUID());
            Networking.sendToTrackingAndSelf(player, new BedPacket(player.getId(), Act.CANCEL, night.bed, night.head, -1));
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        NIGHTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        NIGHTS.clear();
    }
}
