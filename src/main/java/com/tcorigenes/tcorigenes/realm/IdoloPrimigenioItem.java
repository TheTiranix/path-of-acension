// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.item.HintedItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Levanta el portal a Primal Caves (ver PrimalPortal), solo por debajo de la capa 0. Se gasta. */
public class IdoloPrimigenioItem extends HintedItem {
    public IdoloPrimigenioItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos floor = context.getClickedPos().relative(context.getHorizontalDirection(), 2);
        if (level.dimension() != Level.OVERWORLD || floor.getY() >= 0) {
            return refuse(player, "tcorigenes.primal.too_high");
        }
        Direction.Axis axis = context.getHorizontalDirection().getClockWise().getAxis();
        if (!PrimalPortal.raise(level, floor, axis)) {
            return refuse(player, "tcorigenes.primal.no_room");
        }
        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        player.displayClientMessage(Component.translatable("tcorigenes.primal.risen"), true);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult refuse(Player player, String why) {
        player.displayClientMessage(Component.translatable(why), true);
        return InteractionResult.FAIL;
    }
}
