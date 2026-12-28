// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Iterables;
import com.google.common.collect.Multimap;
import com.tcorigenes.tcorigenes.compat.GasMask;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** La mascara de gas ya no es un casco: no entra en esa ranura, y trabaja puesta en Curios (ver GasMask). Los dos metodos publicos son de IForgeItem. */
@Pseudo
@Mixin(targets = "net.pixelbank.burnt.item.GasMaskArmorItem$Helmet", remap = false)
public abstract class GasMaskItemMixin {
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EquipmentSlot.MAINHAND;
    }

    /** No protege nada: sin esto el cartel dice "En la cabeza:" y nada abajo. */
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return ImmutableMultimap.of();
    }

    @Redirect(method = "m_6883_", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Iterables;contains(Ljava/lang/Iterable;Ljava/lang/Object;)Z", remap = false), remap = false)
    private boolean tcorigenes$isWorn(Iterable<?> armor, Object self, ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        return Iterables.contains(armor, self) || holder instanceof LivingEntity living && GasMask.worn(living) == stack;
    }
}
