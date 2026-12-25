// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.tudominio.testamentodelacarne.client.WintryArmorModel;
import com.tudominio.testamentodelacarne.util.WintryArmorMaterial;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** La armadura wintry: placas oscuras con filos de hielo que brillan (texturas wintry_layer_1 y 2, de tools/armor_models/wintry.py). */
public class WintryArmorItem extends ArmorItem {
    public WintryArmorItem(ArmorItem.Type type) {
        super(WintryArmorMaterial.INSTANCE, type, new Properties());
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private WintryArmorModel model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new WintryArmorModel(slot);
                }
                return model; // la pose y las partes visibles se las copia Forge del original
            }
        });
    }
}
