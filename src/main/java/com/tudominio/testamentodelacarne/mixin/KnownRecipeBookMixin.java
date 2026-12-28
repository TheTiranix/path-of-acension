// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** El libro de recetas de vanilla se llena solo al juntar materiales: que no muestre lo que el jugador todavia no aprendio. */
@Mixin(ServerPlayer.class)
public abstract class KnownRecipeBookMixin {
    @ModifyVariable(method = "m_7281_", at = @At("HEAD"), argsOnly = true, remap = false)
    private Collection<Recipe<?>> testamentodelacarne$known(Collection<Recipe<?>> recipes) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        return recipes.stream().<Recipe<?>>filter(recipe -> Knowledge.knows(self, recipe)).toList();
    }
}
