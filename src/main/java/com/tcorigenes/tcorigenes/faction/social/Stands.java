// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.coinflip.CoinflipManager;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.RacialStateSyncPacket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Rotations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Los soportes con armadura de los reinos se pueden robar: hay que tironear un rato y despues tirar la moneda. Si sale, se lleva de una a cinco piezas.
 * Se puede probar todas las veces que haga falta, pero los sets de diamante para arriba tienen alarma: cada intento pide frenarla (Alarm), y si ya suena la
 * alarga. Lo que sale queda marcado como robado.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Stands {
    private static final double WIN = 0.50;
    /** Ganada la moneda, la chance de llevarse mas de una pieza, mas de dos... De cada 100 intentos salen 25 de una, 15 de dos, 6 de tres, 3 de cuatro y 1 de cinco. */
    private static final double[] MORE = {0.50, 0.20, 0.08, 0.02};
    /** Lo que protege cada pieza de diamante; desde ahi el soporte tiene alarma. */
    private static final Map<EquipmentSlot, Integer> DIAMOND = Map.of(EquipmentSlot.HEAD, 3, EquipmentSlot.CHEST, 8, EquipmentSlot.LEGS, 6, EquipmentSlot.FEET, 3);
    /** Con esto los puso la ciudad (KingdomPiece): ninguna mano les saca nada. */
    private static final int LOCKED = 0x3F3F3F;
    /** Cuanto hay que tironear. */
    private static final int PULL = 36;
    private static final double ARM = 4.5;
    /** De arriba para abajo: desde que altura empieza cada pieza. */
    private static final EquipmentSlot[] PARTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};
    private static final double[] FROM = {1.5, 0.85, 0.35, 0.0};
    private static final Map<UUID, Tug> TUGS = new HashMap<>();

    /** Alguien tironeando de una pieza. pose: como estaba parado el soporte. */
    private static final class Tug {
        private final ArmorStand stand;
        private final EquipmentSlot slot;
        private final Kingdom kingdom;
        private final CompoundTag pose;
        private int ticks;

        private Tug(ArmorStand stand, EquipmentSlot slot, Kingdom kingdom) {
            this.stand = stand;
            this.slot = slot;
            this.kingdom = kingdom;
            CompoundTag tag = new CompoundTag();
            stand.addAdditionalSaveData(tag);
            pose = tag.getCompound("Pose");
        }
    }

    private Stands() {
    }

    @SubscribeEvent
    public static void onTouch(PlayerInteractEvent.EntityInteractSpecific event) {
        if (tries(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onHit(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isKept(player, event.getTarget())) {
            event.setCanceled(true); // golpearlo no es empezar a robar: para eso esta el otro boton
        }
    }

    /** Uno de los soportes de una ciudad, que solo se vacian robando. */
    private static boolean isKept(ServerPlayer player, Entity what) {
        return !player.isCreative() && !player.isSpectator() && what instanceof ArmorStand stand && isLocked(stand) && Repairs.place(player.serverLevel(), stand.blockPosition()) != null;
    }

    private static boolean tries(Player who, Entity what) {
        if (!(who instanceof ServerPlayer player) || !isKept(player, what)) {
            return false;
        }
        ArmorStand stand = (ArmorStand) what;
        Repairs.Place city = Repairs.place(player.serverLevel(), stand.blockPosition());
        EquipmentSlot slot = aimed(player, stand);
        if (slot != null && !TUGS.containsKey(player.getUUID()) && !CoinflipManager.isTossing(player)) {
            TUGS.put(player.getUUID(), new Tug(stand, slot, city.kingdom()));
            show(player, true);
        }
        return true;
    }

    /** La pieza a la que apunta; si ahi no queda nada, la primera que haya. */
    @Nullable
    private static EquipmentSlot aimed(ServerPlayer player, ArmorStand stand) {
        double high = stand.getBoundingBox().inflate(0.3).clip(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(6.0)))
                .map(at -> at.y - stand.getY()).orElse(1.0) / stand.getScale();
        for (int i = 0; i < FROM.length; i++) {
            if (high >= FROM[i] && stand.hasItemInSlot(PARTS[i])) {
                return PARTS[i];
            }
        }
        for (EquipmentSlot slot : PARTS) {
            if (stand.hasItemInSlot(slot)) {
                return slot;
            }
        }
        return null;
    }

    private static void show(ServerPlayer player, boolean pulling) {
        Networking.sendToTrackingAndSelf(player, new RacialStateSyncPacket(player.getId(), RacialStateSyncPacket.KIND_PULLING, pulling ? 1 : 0));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        Tug tug = event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer ? TUGS.get(event.player.getUUID()) : null;
        if (tug == null) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        ArmorStand stand = tug.stand;
        boolean held = player.isAlive() && stand.isAlive() && isLocked(stand) && stand.hasItemInSlot(tug.slot) && player.level() == stand.level() && player.distanceTo(stand) < ARM;
        if (held && ++tug.ticks < PULL) {
            shake(tug);
            if (tug.ticks % 9 == 1) {
                player.level().playSound(null, stand.blockPosition(), tug.ticks % 18 == 1 ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.7F,
                        0.6F + 0.012F * tug.ticks);
            }
            return;
        }
        TUGS.remove(player.getUUID());
        CompoundTag tag = new CompoundTag();
        stand.addAdditionalSaveData(tag);
        tag.put("Pose", tug.pose);
        stand.readAdditionalSaveData(tag);
        show(player, false);
        if (held) {
            CoinflipManager.toss(player, WIN, won -> {
                if (stand.isAlive() && isLocked(stand) && player.distanceTo(stand) < 12.0F) {
                    finish(player, stand, tug.slot, tug.kingdom, won);
                }
            });
        }
    }

    /** Se zamarrea la parte del cuerpo de donde tiran, cada vez mas fuerte. */
    private static void shake(Tug tug) {
        float swing = (tug.ticks % 6 < 3 ? 1.0F : -1.0F) * (3.0F + 7.0F * tug.ticks / PULL);
        ArmorStand stand = tug.stand;
        switch (tug.slot) {
            case HEAD -> stand.setHeadPose(new Rotations(-Math.abs(swing), swing, swing));
            case CHEST -> {
                stand.setBodyPose(new Rotations(0.0F, swing, swing * 0.5F));
                stand.setLeftArmPose(new Rotations(-10.0F - swing, 0.0F, -10.0F));
                stand.setRightArmPose(new Rotations(-15.0F + swing, 0.0F, 10.0F));
            }
            case LEGS, FEET -> {
                stand.setLeftLegPose(new Rotations(swing, 0.0F, -1.0F));
                stand.setRightLegPose(new Rotations(-swing, 0.0F, 1.0F));
            }
            case MAINHAND -> stand.setRightArmPose(new Rotations(-15.0F + swing * 2.0F, 0.0F, 10.0F));
            case OFFHAND -> stand.setLeftArmPose(new Rotations(-10.0F + swing * 2.0F, 0.0F, -10.0F));
        }
    }

    /** Es de los que puso la ciudad y nadie robo. */
    public static boolean isLocked(ArmorStand stand) {
        CompoundTag tag = new CompoundTag();
        stand.addAdditionalSaveData(tag);
        return stand.isInvulnerable() && tag.getInt("DisabledSlots") == LOCKED;
    }

    /** El set es de la calidad del diamante o mejor. */
    private static boolean isAlarmed(ArmorStand stand) {
        for (EquipmentSlot slot : PARTS) {
            ItemStack piece = stand.getItemBySlot(slot);
            double armor = piece.getAttributeModifiers(slot).get(Attributes.ARMOR).stream().mapToDouble(AttributeModifier::getAmount).sum();
            if (armor >= DIAMOND.getOrDefault(slot, Integer.MAX_VALUE) || piece.getItem() instanceof TieredItem tool && tool.getTier().getLevel() >= Tiers.DIAMOND.getLevel()) {
                return true;
            }
        }
        return false;
    }

    /** Cuantas piezas salen con la moneda ganada. */
    private static int haul(double roll) {
        int pieces = 1;
        while (pieces <= MORE.length && roll < MORE[pieces - 1]) {
            pieces++;
        }
        return pieces;
    }

    private static void finish(ServerPlayer player, ArmorStand stand, EquipmentSlot slot, Kingdom kingdom, boolean won) {
        boolean alarmed = isAlarmed(stand);
        int taken = 0;
        if (won) {
            // primero la que tironeo, y despues las demas de arriba para abajo
            List<EquipmentSlot> order = new ArrayList<>(List.of(PARTS));
            order.remove(slot);
            order.add(0, slot);
            int most = haul(player.getRandom().nextDouble());
            for (EquipmentSlot next : order) {
                if (taken < most && stand.hasItemInSlot(next)) {
                    ItemStack piece = stand.getItemBySlot(next).copy();
                    stand.setItemSlot(next, ItemStack.EMPTY);
                    Stolen.mark(piece, kingdom);
                    ItemHandlerHelper.giveItemToPlayer(player, piece);
                    taken++;
                }
            }
            if (Arrays.stream(PARTS).noneMatch(stand::hasItemInSlot)) {
                // vacio ya es un soporte comun: se puede romper
                CompoundTag tag = new CompoundTag();
                stand.addAdditionalSaveData(tag);
                tag.putInt("DisabledSlots", 0);
                stand.readAdditionalSaveData(tag);
                stand.setInvulnerable(false);
            }
        }
        player.displayClientMessage(Component.translatable(taken > 1 ? "pa.soporte.robados" : won ? "pa.soporte.robado" : "pa.soporte.perdido", taken)
                .withStyle(won ? ChatFormatting.GOLD : ChatFormatting.DARK_RED), true);
        Crimes.steal(player, kingdom);
        if (alarmed) {
            Alarm.ring(player, stand.blockPosition(), kingdom);
        }
    }
}
