// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.item.HintedItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Enciende el marco de una ciudad antigua (ver TidalPortal). Se gasta. */
public class AbyssalEyeItem extends HintedItem {
    public AbyssalEyeItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null || !TidalPortal.isStone(context.getLevel().getBlockState(pos))) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        if (level.dimension() != Level.OVERWORLD || !TidalPortal.light(level, pos)) {
            player.displayClientMessage(Component.translatable("pa.ossuary.no"), true);
            return InteractionResult.FAIL;
        }
        level.playSound(null, pos, SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, 2.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8F, 0.5F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 2.0, player.getZ(), 120, 6.0, 3.0, 6.0, 0.05);
        if (!player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        player.displayClientMessage(Component.translatable("pa.ossuary.abierto"), true);
        return InteractionResult.CONSUME;
    }
}
