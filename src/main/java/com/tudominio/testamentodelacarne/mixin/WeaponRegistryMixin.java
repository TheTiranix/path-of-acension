// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Better Combat busca el nombre registrado del arma cada vez que alguien la mira, y Better Mob Combat la mira varias veces por criatura en cada tick: en Forge
 * esa busqueda es lenta. El nombre de un objeto no cambia nunca, asi que se guarda.
 */
@Pseudo
@Mixin(targets = "net.bettercombat.logic.WeaponRegistry", remap = false)
public abstract class WeaponRegistryMixin {
    private static final Map<Object, ResourceLocation> testamentodelacarne$NAMES = new ConcurrentHashMap<>();

    @Redirect(method = "getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/DefaultedRegistry;m_7981_(Ljava/lang/Object;)Lnet/minecraft/resources/ResourceLocation;"), require = 0)
    private static ResourceLocation testamentodelacarne$name(DefaultedRegistry<Item> items, Object item) {
        return testamentodelacarne$NAMES.computeIfAbsent(item, i -> items.getKey((Item) i));
    }
}
