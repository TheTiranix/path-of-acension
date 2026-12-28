// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne;

import com.github.L_Ender.cataclysm.client.model.CMModelLayers;
import com.github.L_Ender.cataclysm.client.model.armor.Ignitium_Armor_Model;
import com.tcorigenes.tcorigenes.client.PlateArmor;
import java.util.NoSuchElementException;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Armadura con el modelo del ignitium de Cataclysm (pedido de alejandr0), pero sin los cuernos y con lo que sobresale de los hombros (las puas,
 * no la hombrera) un 75% mas chico. La textura propia (crema con detalles de diamante para el arcano, acero negro con detalles de diamante para el black steel)
 * esta en textures/models/armor/<prefijo>_ignitium(.png | _legs.png); la manga la pinta tools/armor_models/brazos.py.
 */
public class IgnitiumStyleArmorItem extends ArmorItem {
    private static Ignitium_Armor_Model main;
    private static Ignitium_Armor_Model legs;
    private final String prefix;

    public IgnitiumStyleArmorItem(String prefix, ArmorMaterial material, ArmorItem.Type type, Properties properties) {
        super(material, type, properties);
        this.prefix = prefix;
    }

    private static void part(ModelPart parent, String name, Consumer<ModelPart> action) {
        try {
            action.accept(parent.getChild(name));
        } catch (NoSuchElementException ignored) {
            // otra version del modelo: se deja como esta
        }
    }

    private static void shrink(ModelPart spike) {
        spike.xScale = 0.25F;
        spike.yScale = 0.25F;
        spike.zScale = 0.25F;
        spike.y = -8.1F; // achicada sobre su centro quedaria flotando encima de la hombrera
    }

    private static Ignitium_Armor_Model build(ModelLayerLocation layer) {
        Ignitium_Armor_Model model = new Ignitium_Armor_Model(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
        part(model.rightArm, "right_shoulderpad", pad -> part(pad, "right_spike", IgnitiumStyleArmorItem::shrink));
        part(model.leftArm, "left_shoulderpad", pad -> part(pad, "left_spike", IgnitiumStyleArmorItem::shrink));
        return model;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (slot == EquipmentSlot.HEAD) {
                    return PlateArmor.helm();
                }
                if (slot == EquipmentSlot.LEGS) {
                    if (legs == null) {
                        legs = build(CMModelLayers.IGNITIUM_ARMOR_MODEL_LEGS);
                    }
                    return legs;
                }
                if (main == null) {
                    main = build(CMModelLayers.IGNITIUM_ARMOR_MODEL);
                }
                return main;
            }
        });
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        String part = slot == EquipmentSlot.HEAD ? "_helm" : slot == EquipmentSlot.LEGS ? "_ignitium_legs" : "_ignitium";
        return "testamentodelacarne:textures/models/armor/" + this.prefix + part + ".png";
    }
}
