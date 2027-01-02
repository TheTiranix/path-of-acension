// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Just Enough Resources arma de nuevo todos los registros de Minecraft cada vez que pregunta por un bioma, y eran siete segundos al entrar a cada mundo. Con una vez alcanza: no cambian. */
@Pseudo
@Mixin(targets = "jeresources.api.util.BiomeHelper", remap = false)
public abstract class JerBiomesMixin {
    @Unique
    private static HolderLookup.Provider tcorigenes$registries;

    @Redirect(method = {"getAllBiomes", "getBiome", "getBiomes"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/data/registries/VanillaRegistries;m_255371_()Lnet/minecraft/core/HolderLookup$Provider;"), remap = false, require = 0)
    private static HolderLookup.Provider tcorigenes$once() {
        if (tcorigenes$registries == null) {
            tcorigenes$registries = VanillaRegistries.createLookup();
        }
        return tcorigenes$registries;
    }
}
