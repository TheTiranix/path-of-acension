// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.faction.KingdomEvents;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Las criaturas que nacen con el terreno (los dragones de los nidos, los mobs de una estructura) entran al mundo solo por aca. */
@Mixin(ServerLevel.class)
public abstract class KingdomIntrudersMixin {
    @ModifyVariable(method = "m_143327_", at = @At("HEAD"), argsOnly = true, remap = false) // addWorldGenChunkEntities
    private Stream<Entity> testamentodelacarne$born(Stream<Entity> born) {
        return born.peek(KingdomEvents::onTerrainBorn);
    }
}
