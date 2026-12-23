// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.coinflip.CoinflipManager;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.kingdom.Repairs;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * Los soportes con armadura de los reinos se pueden robar, pero tocarlos o pegarles tira la moneda, y casi siempre sale en contra: ese soporte queda trabado
 * para ese jugador. Si gana se lleva todo, marcado como robado. Gane o pierda, algunos tienen alarma.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Stands {
    public static final double WIN = 0.15;
    private static final double ALARM = 0.3;
    /** Con esto los puso la ciudad (KingdomPiece): ninguna mano les saca nada. */
    private static final int LOCKED = 0x3F3F3F;
    private static final String LOST = "pa_soporte_";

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
        if (tries(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    private static boolean tries(Player who, Entity what) {
        if (!(who instanceof ServerPlayer player) || player.isCreative() || player.isSpectator() || !(what instanceof ArmorStand stand) || !isLocked(stand)) {
            return false;
        }
        Repairs.Place city = Repairs.place(player.serverLevel(), stand.blockPosition());
        if (city == null) {
            return false;
        }
        String lost = LOST + player.getUUID();
        if (stand.getPersistentData().getBoolean(lost)) {
            player.displayClientMessage(Component.translatable("pa.soporte.trabado").withStyle(ChatFormatting.DARK_RED), true);
            return true;
        }
        UUID id = stand.getUUID();
        CoinflipManager.toss(player, WIN, won -> {
            if (player.serverLevel().getEntity(id) instanceof ArmorStand still && still.isAlive() && isLocked(still) && player.distanceTo(still) < 12.0F) {
                finish(player, still, city.kingdom(), won);
            }
        });
        return true;
    }

    /** Es de los que puso la ciudad y nadie robo. */
    public static boolean isLocked(ArmorStand stand) {
        CompoundTag tag = new CompoundTag();
        stand.addAdditionalSaveData(tag);
        return stand.isInvulnerable() && tag.getInt("DisabledSlots") == LOCKED;
    }

    private static void finish(ServerPlayer player, ArmorStand stand, Kingdom kingdom, boolean won) {
        if (won) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack piece = stand.getItemBySlot(slot).copy();
                stand.setItemSlot(slot, ItemStack.EMPTY);
                if (!piece.isEmpty()) {
                    Stolen.mark(piece, kingdom);
                    ItemHandlerHelper.giveItemToPlayer(player, piece);
                }
            }
            // vacio ya es un soporte comun: se puede romper
            CompoundTag tag = new CompoundTag();
            stand.addAdditionalSaveData(tag);
            tag.putInt("DisabledSlots", 0);
            stand.readAdditionalSaveData(tag);
            stand.setInvulnerable(false);
            player.displayClientMessage(Component.translatable("pa.soporte.robado").withStyle(ChatFormatting.GOLD), true);
        } else {
            stand.getPersistentData().putBoolean(LOST + player.getUUID(), true);
            player.displayClientMessage(Component.translatable("pa.soporte.perdido").withStyle(ChatFormatting.DARK_RED), true);
        }
        Crimes.steal(player, kingdom);
        if (player.getRandom().nextDouble() < ALARM) {
            Alarm.ring(player, stand.blockPosition(), kingdom);
        }
    }
}
