// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tudominio.testamentodelacarne.crafting.CraftingGate;
import com.tudominio.testamentodelacarne.crafting.ModCrafting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pedido de alejandr0: la mesa celestial, que Celestisynth habia dejado sin uso, vuelve a servir y es la mas avanzada (nivel 5, ver CraftingGate). */
@Mixin(targets = "com.aqutheseal.celestisynth.common.block.CelestialCraftingTable", remap = false)
public abstract class CelestialCraftingTableMixin {

    @Inject(method = "m_6227_", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void testamentodelacarne$open(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (!level.isClientSide) {
            ModCrafting.openGrid(level, pos, player, (Block) (Object) this, CraftingGate.CELESTIAL, "container.testamentodelacarne.celestial_crafting");
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
