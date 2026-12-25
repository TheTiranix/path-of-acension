// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/** Archevoker (Iron's Spellbooks): protege como la Electromancer, pero cada pieza suma mucha magia encima de la que ya da. */
@EventBusSubscriber(modid = "tcorigenes")
public final class ArchevokerMagic {
    private record Bonus(String attribute, double amount, AttributeModifier.Operation operation) {
    }

    private static final Bonus[] BONUSES = {
            new Bonus("irons_spellbooks:evocation_spell_power", 0.25, AttributeModifier.Operation.MULTIPLY_BASE),
            new Bonus("irons_spellbooks:spell_power", 0.10, AttributeModifier.Operation.MULTIPLY_BASE),
            new Bonus("irons_spellbooks:cooldown_reduction", 0.05, AttributeModifier.Operation.MULTIPLY_BASE),
            new Bonus("irons_spellbooks:mana_regen", 0.15, AttributeModifier.Operation.MULTIPLY_BASE),
            new Bonus("irons_spellbooks:max_mana", 150.0, AttributeModifier.Operation.ADDITION)};

    private ArchevokerMagic() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != event.getSlotType()) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(armor);
        if (id == null || !id.getNamespace().equals("irons_spellbooks") || !id.getPath().startsWith("archevoker_")) {
            return;
        }
        for (Bonus bonus : BONUSES) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.parse(bonus.attribute));
            if (attribute != null) {
                UUID uuid = UUID.nameUUIDFromBytes(("tcorigenes:archevoker_" + armor.getEquipmentSlot() + bonus.attribute).getBytes());
                event.addModifier(attribute, new AttributeModifier(uuid, "Archevoker", bonus.amount, bonus.operation));
            }
        }
    }
}
