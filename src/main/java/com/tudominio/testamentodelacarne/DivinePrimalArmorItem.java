// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.tcorigenes.tcorigenes.client.PlateArmor;
import com.tudominio.testamentodelacarne.client.Recolored;
import com.tudominio.testamentodelacarne.util.ModArmorMaterials;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;

/** La Divine Primal Armor: la forma de la armadura de dark metal de Born in Chaos, gris y con los filos dorados. Sus numeros estan en WeaponBalance y DivineArmorTweaks. */
public class DivinePrimalArmorItem extends ArmorItem {
    private final ResourceLocation base;

    public DivinePrimalArmorItem(ArmorItem.Type type) {
        super(ModArmorMaterials.DIVINE, type, new Properties().fireResistant());
        base = new ResourceLocation("born_in_chaos_v1", "dark_metal_armor_" + type.getName());
    }

    private ItemStack base() {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(base));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                ItemStack dark = base();
                return dark.isEmpty() ? original : PlateArmor.withOriginal(() -> IClientItemExtensions.of(dark).getHumanoidArmorModel(entity, dark, slot, original));
            }
        });
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        ItemStack dark = base();
        String texture = dark.isEmpty() || type != null ? null : PlateArmor.withOriginal(() -> dark.getItem().getArmorTexture(dark, entity, slot, null));
        return texture == null ? "minecraft:textures/models/armor/netherite_layer_" + (slot == EquipmentSlot.LEGS ? 2 : 1) + ".png"
                : Recolored.of(new ResourceLocation(texture), "divine_primal").toString();
    }
}
