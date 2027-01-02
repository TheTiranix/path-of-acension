// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los dos escalones de los atributos porcentuales: los secundarios (objetos, arbol, efectos de estado) se suman entre si, y los primarios (raza, clase) se aplican despues, sobre todo lo anterior.
 * En Minecraft son MULTIPLY_BASE y MULTIPLY_TOTAL. Los efectos de estado, que traen el segundo, pasan al primero.
 */
@EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD)
public final class PercentTiers {
    private PercentTiers() {
    }

    @SubscribeEvent
    public static void onLoaded(FMLLoadCompleteEvent event) {
        event.enqueueWork(() -> {
            for (MobEffect effect : ForgeRegistries.MOB_EFFECTS) {
                effect.getAttributeModifiers().replaceAll((attribute, its) -> its.getOperation() != Operation.MULTIPLY_TOTAL ? its : new AttributeModifier(its.getId(), its::getName, its.getAmount(), Operation.MULTIPLY_BASE));
            }
        });
    }

    /** Agrega de cual de los dos es un renglon que dice cuanto cambia un atributo. Lo que suma puntos queda como esta. */
    public static MutableComponent mark(MutableComponent line, Operation operation) {
        return operation == Operation.ADDITION ? line : line.append(" ").append(label(operation));
    }

    public static Component label(Operation operation) {
        return Component.translatable(operation == Operation.MULTIPLY_BASE ? "pa.porcentual.secundario" : "pa.porcentual.primario").withStyle(ChatFormatting.DARK_GRAY);
    }
}
