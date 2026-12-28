// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.tcorigenes.tcorigenes.client.KimonoArmor;
import com.tudominio.testamentodelacarne.util.ModArmorMaterials;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Capucha, hakama y getas: lo que le faltaba al kimono inquietante de Alex's Mobs para ser un set (la pechera sigue siendo la suya, que la sueltan los murmur). Modelo de tools/armor_models/kimono.py. */
public class UnsettlingArmorItem extends ArmorItem {
    public UnsettlingArmorItem(ArmorItem.Type type) {
        super(ModArmorMaterials.UNSETTLING, type, new Properties());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "testamentodelacarne:textures/models/armor/unsettling" + (slot == EquipmentSlot.FEET ? "_feet" : "") + ".png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return KimonoArmor.model(slot);
            }
        });
    }
}
