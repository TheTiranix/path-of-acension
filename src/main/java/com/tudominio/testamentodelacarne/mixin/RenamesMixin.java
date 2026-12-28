// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Los nombres que les cambiamos a cosas de otros mods (assets/tcorigenes/renames). En un lang comun no alcanza: si dos mods traducen la misma clave gana el que el
 * juego lea ultimo, y en ingles ganaba casi siempre el original.
 */
@Mixin(ClientLanguage.class)
public abstract class RenamesMixin {
    @Shadow(remap = false)
    @Final
    @Mutable
    private Map<String, String> f_118910_; // storage

    @Inject(method = "m_264420_", remap = false, at = @At("RETURN")) // loadFrom
    private static void tcorigenes$rename(ResourceManager manager, List<String> languages, boolean rightToLeft, CallbackInfoReturnable<ClientLanguage> info) {
        Map<String, String> names = new HashMap<>();
        for (String language : languages) {
            manager.getResource(ResourceLocation.fromNamespaceAndPath("tcorigenes", "renames/" + language + ".json")).ifPresent(file -> {
                try (InputStream in = file.open()) {
                    Language.loadFromJson(in, names::put);
                } catch (IOException e) {
                    LogUtils.getLogger().warn("[tcorigenes] No se pudieron leer los nombres de {}", language, e);
                }
            });
        }
        RenamesMixin made = (RenamesMixin) (Object) info.getReturnValue();
        Map<String, String> all = new HashMap<>(made.f_118910_);
        all.putAll(names);
        made.f_118910_ = all;
    }
}
