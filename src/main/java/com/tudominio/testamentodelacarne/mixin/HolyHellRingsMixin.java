// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Holy Hell le agrega sus dos anillos al dibujante de jugadores cada vez que dibuja a uno, y no los saca nunca: en 20 minutos en tercera persona eran decenas de
 * miles de capas y dibujar al jugador se llevaba un quinto del tiempo. Con agregarlos una vez a cada dibujante alcanza.
 */
@Pseudo
@Mixin(targets = "com.dead_comedian.holyhell.event.RenderRingEvents", remap = false)
public abstract class HolyHellRingsMixin {
    @Unique
    private static final Set<PlayerRenderer> tcorigenes$done = Collections.newSetFromMap(new WeakHashMap<>());

    @Inject(method = "renderRings", at = @At("HEAD"), cancellable = true, remap = false)
    private static void tcorigenes$onlyOnce(RenderPlayerEvent.Pre event, CallbackInfo ci) {
        if (!tcorigenes$done.add(event.getRenderer())) {
            ci.cancel();
        }
    }
}
