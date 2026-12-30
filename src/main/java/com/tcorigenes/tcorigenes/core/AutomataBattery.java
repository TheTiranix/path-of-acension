// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.attributes.OriginBonuses;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.compat.TanCompat;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.BatteryPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El Autómata no come, no bebe ni se cansa: anda con una bateria. Llena dura dos dias de juego sin hacer nada (la mitad corriendo) y se recarga quemando carbon o algo mejor
 * (click derecho) o tomando agua electronizada, que hace el mismo con la F mirando agua comun. Sin bateria se arrastra y no puede correr ni usar su habilidad.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class AutomataBattery {
    private static final String KEY = "pa_battery";
    private static final float FULL = 100.0F;
    /** Lo que gasta por segundo quieto, lo que suma corriendo y lo que cuesta cada golpe. */
    private static final float IDLE = FULL / 2400.0F, RUN = IDLE, HIT = 0.06F;
    /** Lo que da un carbon; lo demas, segun cuanto dure prendido. */
    private static final float COAL = 20.0F;
    private static final int COAL_TICKS = 1600;
    private static final float SIP = 10.0F;
    private static final double DRY = -0.40, REACH = 6.0;
    private static final int CHARGE_PAUSE = 20;
    /** Lo ultimo que se le aviso a cada cliente. */
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    /** La del jugador de este cliente. */
    private static int mine = (int) FULL;

    private AutomataBattery() {
    }

    public static boolean isAutomata(Player player) {
        return player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).map(info -> info.getRace() == Race.AUTOMATA).orElse(false);
    }

    public static float charge(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        return kept.contains(KEY) ? kept.getFloat(KEY) : FULL;
    }

    /** De 0 a 100, lo que muestra la barra. */
    public static int shown() {
        return mine;
    }

    public static void show(int charge) {
        mine = charge;
    }

    /** Suma o gasta. */
    public static void add(ServerPlayer player, float amount) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        float before = charge(player), now = Math.max(0.0F, Math.min(FULL, before + amount));
        kept.putFloat(KEY, now);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        for (int mark : new int[] {20, 5, 0}) {
            if (before > mark && now <= mark) {
                player.displayClientMessage(Component.translatable(mark == 0 ? "pa.battery.empty" : "pa.battery.low", mark), true);
                break;
            }
        }
        int whole = (int) Math.ceil(now);
        if (!Integer.valueOf(whole).equals(SENT.put(player.getUUID(), whole))) {
            Networking.sendToPlayer(player, new BatteryPacket(whole));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        if (!isAutomata(player)) {
            if (SENT.remove(player.getUUID()) != null) {
                dry(player, false);
            }
            return;
        }
        add(player, player.isCreative() || player.isSpectator() ? 0.0F : player.isSprinting() ? -IDLE - RUN : -IDLE);
        boolean empty = charge(player) <= 0.0F;
        dry(player, empty);
        // con seis de hambre el juego no deja correr ni cura solo: es justo lo que le pasa sin bateria
        player.getFoodData().setFoodLevel(empty ? 6 : 20);
        player.getFoodData().setSaturation(0.0F);
        player.getFoodData().setExhaustion(0.0F);
        if (TanCompat.isLoaded()) {
            TanCompat.fillThirst(player);
        }
    }

    private static void dry(ServerPlayer player, boolean empty) {
        OriginBonuses.set(player, "battery", Attributes.MOVEMENT_SPEED, empty ? DRY : 0.0);
        OriginBonuses.set(player, "battery", Attributes.ATTACK_SPEED, empty ? DRY : 0.0);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isCreative() && isAutomata(player)) {
            add(player, -HIT);
        }
    }

    /** Lo que carga ese combustible, o 0 si rinde menos que el carbon. */
    private static float fuel(ItemStack stack) {
        int burns = stack.isEmpty() ? 0 : ForgeHooks.getBurnTime(stack, null);
        return burns < COAL_TICKS ? 0.0F : COAL * (float) Math.pow(burns / (double) COAL_TICKS, 0.75);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        float gain = fuel(stack);
        if (gain <= 0.0F || !isAutomata(player) || player.getCooldowns().isOnCooldown(stack.getItem())) {
            return;
        }
        if ((player.level().isClientSide() ? mine : charge(player)) >= FULL) {
            player.displayClientMessage(Component.translatable("pa.battery.full"), true);
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        player.getCooldowns().addCooldown(stack.getItem(), CHARGE_PAUSE);
        if (player instanceof ServerPlayer worker) {
            ItemStack left = stack.getCraftingRemainingItem();
            if (!worker.isCreative()) {
                stack.shrink(1);
                if (!left.isEmpty() && !worker.addItem(left)) {
                    worker.drop(left, false);
                }
            }
            add(worker, gain);
            charged(worker);
        }
    }

    private static void charged(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("pa.battery.charged", (int) Math.ceil(charge(player))), true);
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.65), player.getZ(), 18, 0.3, 0.35, 0.3, 0.1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.35F, 1.7F);
    }

    /** La F mirando agua: la comun queda electronizada, y la electronizada se la toma (ElectrifyPacket). */
    public static void touchWater(ServerPlayer player, BlockPos at) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(at);
        if (!isAutomata(player) || !player.isAlive() || player.isSpectator() || at.distToCenterSqr(player.getEyePosition()) > REACH * REACH || !player.mayInteract(level, at)) {
            return;
        }
        if (state.is(ModBlocks.ELECTRIFIED_WATER.get())) {
            if (charge(player) >= FULL) {
                player.displayClientMessage(Component.translatable("pa.battery.full"), true);
                return;
            }
            level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            level.playSound(null, at, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6F, 0.8F);
            add(player, SIP);
            charged(player);
        } else if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
            level.setBlockAndUpdate(at, ModBlocks.ELECTRIFIED_WATER.get().defaultBlockState());
            level.playSound(null, at, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.25F, 1.9F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 24, 0.35, 0.2, 0.35, 0.15);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
