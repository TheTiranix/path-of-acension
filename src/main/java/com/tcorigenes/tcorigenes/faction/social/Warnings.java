// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.mojang.brigadier.CommandDispatcher;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Antes de abrir un cofre prohibido avisa en rojo lo que le espera; el segundo clic lo abre. El aviso se puede apagar (/cofres aviso no). */
@EventBusSubscriber(modid = "tcorigenes")
public final class Warnings {
    private static final String OFF = "pa_sin_aviso_cofres";
    /** Ticks que vale un aviso para abrir ese cofre. */
    private static final int LASTS = 400;

    private record Warned(BlockPos pos, long until) {
    }

    private static final Map<UUID, Warned> WARNED = new HashMap<>();

    private Warnings() {
    }

    /** Antes que la moneda (CoinflipManager). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof PrivateChestBlockEntity chest)) {
            return;
        }
        Kingdom kingdom = Kingdom.byId(chest.getKingdom());
        if (kingdom == null || saved(player).getBoolean(OFF)) {
            return;
        }
        long now = player.level().getGameTime();
        Warned last = WARNED.get(player.getUUID());
        if (last != null && last.pos.equals(event.getPos()) && now < last.until) {
            return;
        }
        WARNED.put(player.getUUID(), new Warned(event.getPos().immutable(), now + LASTS));
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        player.sendSystemMessage(Component.translatable("pa.cofre.prohibido", kingdom.getDisplayName()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.translatable("pa.cofre.muerte").withStyle(ChatFormatting.RED));
        if (chest.isSecret()) {
            player.sendSystemMessage(Component.translatable("pa.cofre.raro").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
        player.sendSystemMessage(Component.translatable("pa.cofre.apagar").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cofres aviso no"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/cofres aviso no")))));
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        WARNED.remove(event.getEntity().getUUID());
    }

    private static CompoundTag saved(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) {
            all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return all.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cofres").then(Commands.literal("aviso")
                .then(Commands.literal("no").executes(c -> set(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("si").executes(c -> set(c.getSource().getPlayerOrException(), false)))));
    }

    private static int set(ServerPlayer player, boolean off) {
        saved(player).putBoolean(OFF, off);
        player.sendSystemMessage(Component.translatable(off ? "pa.cofre.apagado" : "pa.cofre.prendido").withStyle(ChatFormatting.GRAY));
        return 1;
    }
}
