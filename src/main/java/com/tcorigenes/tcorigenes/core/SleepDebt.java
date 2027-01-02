// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.hell.ModSounds;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SleepDebtPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.entity.player.SleepingLocationCheckEvent;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * La falta de sueño (pedido de alejandr0), solo en supervivencia. Cuenta el tiempo despierto y a los 2, 3, 4, 5 y 6 dias mas 20 minutos va empeorando; en la ultima
 * etapa se desmaya donde este. Lo que se ve y como responde el cuerpo lo hace client.Drowsy.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class SleepDebt {
    /** Desmayarse: la ultima etapa. */
    public static final int FAINTS = 5;
    private static final String AWAKE = "pa_awake";
    /** Los 20 minutos que se suman a los dias. */
    private static final int GRACE = 24000;
    /** Lo que se pierde de velocidad y de velocidad de ataque, y de daño, en cada etapa. */
    private static final double[] SLOW = {0.0, 0.05, 0.10, 0.15, 0.20, 0.20};
    private static final double[] WEAK = {0.0, 0.0, 0.05, 0.10, 0.15, 0.15};
    private static final UUID SPEED_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000071");
    private static final UUID ATTACK_ID = UUID.fromString("5b1f1c30-0a52-4b1e-9d2a-7e1a00000072");
    /** Cuanto dura el desmayo si es de dia; de noche duerme hasta la mañana. */
    private static final int FAINT_TICKS = 300;
    /** Si lo despiertan de un golpe, cuanto aguanta hasta volver a caer. */
    private static final int SECOND_WIND = 600;

    /** La etapa que ya tiene puesta cada uno; sin entrada, hay que ponersela de nuevo. */
    private static final Map<UUID, Integer> STAGES = new HashMap<>();
    /** Los desmayados, y hasta que tick. */
    private static final Map<UUID, Long> FAINTED = new HashMap<>();

    private SleepDebt() {
    }

    /** Lo que le queda de daño, de 0 a 1. */
    public static double strength(Player player) {
        return 1.0 - WEAK[STAGES.getOrDefault(player.getUUID(), 0)];
    }

    private static int stageAt(long awake) {
        return (int) Mth.clamp((awake - GRACE) / DayClock.DAY - 1, 0, FAINTS);
    }

    private static long awake(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getLong(AWAKE);
    }

    private static void setAwake(Player player, long ticks) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putLong(AWAKE, ticks);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    public static boolean isFainted(Player player) {
        return FAINTED.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (isFainted(player)) {
            if (!player.isSleeping()) { // lo desperto un golpe
                FAINTED.remove(player.getUUID());
                if (STAGES.getOrDefault(player.getUUID(), 0) == FAINTS) { // y no un borracho
                    setAwake(player, GRACE + DayClock.DAY * (FAINTS + 1) - SECOND_WIND);
                }
            } else if (player.level().getGameTime() >= FAINTED.get(player.getUUID())) {
                player.stopSleepInBed(false, true);
            }
            return;
        }
        if (player.tickCount % 20 != 0 || !player.isAlive()) {
            return;
        }
        boolean counts = player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
        if (counts && !player.isSleeping()) {
            setAwake(player, awake(player) + 20);
        }
        int stage = counts ? stageAt(awake(player)) : 0;
        Integer before = STAGES.put(player.getUUID(), stage);
        if (before == null || before != stage) {
            slow(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, stage);
            slow(player.getAttribute(Attributes.ATTACK_SPEED), ATTACK_ID, stage);
            Networking.sendToPlayer(player, new SleepDebtPacket(stage));
            if (stage > (before == null ? 0 : before)) {
                player.sendSystemMessage(Component.translatable("pa.sleep." + stage).withStyle(stage < 3 ? ChatFormatting.GOLD : stage < 5 ? ChatFormatting.RED : ChatFormatting.DARK_RED));
            }
        }
        if (stage > 0 && !player.isSleeping() && player.getRandom().nextInt(45) == 0) {
            player.level().playSound(null, player, ModSounds.YAWN.get(), SoundSource.PLAYERS, 0.7F, 0.95F + player.getRandom().nextFloat() * 0.12F);
        }
        if (stage == FAINTS) {
            if (collapse(player, FAINT_TICKS) && player.level().isNight()) {
                player.serverLevel().updateSleepingPlayerList(); // cuenta como cualquiera que duerme: pasa la noche
            }
        }
    }

    /** MULTIPLY_TOTAL: descuenta de lo que quede despues de todo lo demas. */
    private static void slow(AttributeInstance instance, UUID id, int stage) {
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (stage > 0) {
            instance.addTransientModifier(new AttributeModifier(id, "Sueño", -SLOW[stage], AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    /** Cae donde esta, si esta parado en algo firme; si no, lo vuelve a intentar al segundo. */
    static boolean collapse(ServerPlayer player, int ticks) {
        if (player.isPassenger()) {
            player.stopRiding();
        } else if (player.onGround() && !player.isInWater() && !player.isInLava() && !player.isSleeping()) {
            player.closeContainer();
            Vec3 at = player.position();
            FAINTED.put(player.getUUID(), player.level().getGameTime() + ticks);
            player.startSleeping(player.blockPosition());
            player.setPos(at); // startSleeping lo sube a la altura de un colchon
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && (player.getSleepTimer() >= 100 || !event.updateLevel())) { // sin updateLevel: lo desperto la mañana
            setAwake(player, 0);
            FAINTED.remove(player.getUUID());
        }
    }

    /** Desmayado se duerme tambien de dia y sin cama. */
    @SubscribeEvent
    public static void onTimeCheck(SleepingTimeCheckEvent event) {
        if (isFainted(event.getEntity())) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    /** En el cliente manda lo que diga el servidor. */
    @SubscribeEvent
    public static void onPlaceCheck(SleepingLocationCheckEvent event) {
        if (event.getEntity() instanceof Player player && (player.level().isClientSide() || isFainted(player))) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    /** Todo lo que lastima el jugador: cuerpo a cuerpo, a distancia o magia. Al final, para que cada golpe se descuente una sola vez. */
    @SubscribeEvent(priority = EventPriority.HIGH) // antes que los numeros de daño
    public static void onDamage(LivingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()) {
            double lost = WEAK[STAGES.getOrDefault(player.getUUID(), 0)];
            if (lost > 0.0) {
                event.setAmount((float) (event.getAmount() * (1.0 - lost)));
            }
        }
    }

    /** Morir borra el cansancio; en los dos casos el jugador es otro objeto y hay que volver a ponerle lo suyo. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            setAwake(event.getEntity(), 0);
        }
        forget(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        forget(event.getEntity());
    }

    private static void forget(Player player) {
        STAGES.remove(player.getUUID());
        FAINTED.remove(player.getUUID());
    }
}
