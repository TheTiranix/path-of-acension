// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.tcorigenes.tcorigenes.core.SoulboundItems;
import com.tudominio.testamentodelacarne.util.ModTiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Espada "atada al alma" del jugador: no se puede dañar/reparar (isDamageable/isRepairable = false),
 * usa el ANIMA_TIER (ver ModTiers) y sus tres niveles solo varian en dano/velocidad/alcance de ataque.
 */
public class AnimaSwordItem extends SwordItem {
    private final Multimap<Attribute, AttributeModifier> attributeModifiers;
    private final boolean foil;

    public AnimaSwordItem(float attackDamage, float attackSpeed, float attackRange, Properties properties) {
        this(attackDamage, attackSpeed, attackRange, properties, false);
    }

    /** foil = true para las variantes T3 (brillo de encantado, pedido de alejandr0). */
    public AnimaSwordItem(float attackDamage, float attackSpeed, float attackRange, Properties properties, boolean foil) {
        super(ModTiers.ANIMA_TIER, 0, 0.0F, properties);
        this.foil = foil;

        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", attackDamage, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED,
                new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", attackSpeed, AttributeModifier.Operation.ADDITION));

        Attribute attackRangeAttribute = (Attribute) ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.parse("forge:attack_range"));
        if (attackRangeAttribute != null) {
            builder.put(attackRangeAttribute,
                    new AttributeModifier("Weapon range modifier", attackRange - 3.0, AttributeModifier.Operation.ADDITION));
        }

        this.attributeModifiers = builder.build();
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return this.foil;
    }

    @Override
    public boolean isRepairable(ItemStack stack) {
        return false;
    }

    /** La copia racial del Ender Warrior (ver SoulboundItems) no se puede ni tirar a mano. */
    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        return !SoulboundItems.isSoulbound(item) && !DualScythe.isCopy(item);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.attributeModifiers : super.getDefaultAttributeModifiers(slot);
    }
}
