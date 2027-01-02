// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import com.tcorigenes.tcorigenes.block.PrivateChestBlockEntity;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.lang.reflect.Method;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** Irse con un cofre privado en brazos (Carry On): si tiene alarma suena en el acto, y a quien lo vean cargandolo lo matan. El reino del cofre se anota en el jugador. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Hauling {
    private static final String KEY = "pa_cofre_ajeno";
    private static final int EVERY = 10;
    private static final double FAR = 40.0;
    @Nullable
    private static Method data, block;
    private static boolean looked;

    private Hauling() {
    }

    /** Lo acaba de levantar (CarryOnChestMixin). */
    public static void lifted(ServerPlayer player, BlockPos pos, PrivateChestBlockEntity chest) {
        Kingdom kingdom = Kingdom.byId(chest.getKingdom());
        if (kingdom == null || player.isCreative()) {
            return;
        }
        player.getPersistentData().putString(KEY, kingdom.id());
        Crimes.steal(player, kingdom);
        if (chest.isSecret()) {
            Alarm.trip(player, pos, kingdom);
        }
    }

    /** Lo que lleva en brazos ahora; null si nada. */
    @Nullable
    private static BlockState carried(Player player) {
        try {
            if (!looked) {
                looked = true;
                data = Class.forName("tschipp.carryon.common.carry.CarryOnDataManager").getMethod("getCarryData", Player.class);
                block = data.getReturnType().getMethod("getBlock");
            }
            return block == null ? null : (BlockState) block.invoke(data.invoke(null, player));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null; // sin Carry On, o lleva otra cosa
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.tickCount % EVERY != 0 || !(event.player instanceof ServerPlayer player) || !player.getPersistentData().contains(KEY)) {
            return;
        }
        Kingdom kingdom = Kingdom.byId(player.getPersistentData().getString(KEY));
        BlockState held = carried(player);
        if (kingdom == null || held == null || !held.is(ModBlocks.PRIVATE_CHEST.get())) {
            player.getPersistentData().remove(KEY); // lo solto
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        for (FactionNpcEntity npc : player.level().getEntitiesOfClass(FactionNpcEntity.class, player.getBoundingBox().inflate(FAR), n -> n.isAlive() && n.getKingdom() == kingdom && n.getTarget() != player && Crimes.sees(n, player))) {
            Crimes.caught(player, npc);
            if (npc.mind().fights()) {
                npc.setTarget(player);
                player.displayClientMessage(Component.translatable("pa.cofre.cargado", npc.getName()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
            }
        }
    }
}
