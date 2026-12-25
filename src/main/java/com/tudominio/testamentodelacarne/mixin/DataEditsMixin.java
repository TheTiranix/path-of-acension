// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.tcorigenes.tcorigenes.core.DataEdits;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Las recetas y el botin de otros mods se corrigen apenas se leen, antes de que nadie los interprete (ver DataEdits). */
@Mixin(SimpleJsonResourceReloadListener.class)
public class DataEditsMixin {
    @Inject(method = "m_278771_", remap = false, at = @At("TAIL")) // scanDirectory
    private static void testamentodelacarne$edit(ResourceManager manager, String directory, Gson gson, Map<ResourceLocation, JsonElement> files, CallbackInfo info) {
        DataEdits.apply(directory, files);
    }
}
