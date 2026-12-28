// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Los modelos del set del kimono inquietante (tools/armor_models/kimono.py). Las getas van aparte: comparten las piernas con la hakama. */
@Mod.EventBusSubscriber(modid = "tcorigenes", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KimonoArmor {
    private static final ModelLayerLocation CLOTH = layer("cloth"), FEET = layer("feet");
    private static HumanoidModel<LivingEntity> cloth, feet;

    private KimonoArmor() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("tcorigenes", "kimono"), name);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CLOTH, KimonoLayers::cloth);
        event.registerLayerDefinition(FEET, KimonoLayers::feet);
    }

    /** Con los recursos recargados, los modelos se hornean de nuevo. */
    @SubscribeEvent
    public static void onBake(EntityRenderersEvent.AddLayers event) {
        cloth = null;
        feet = null;
    }

    public static HumanoidModel<?> model(EquipmentSlot slot) {
        if (cloth == null) {
            cloth = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CLOTH));
            feet = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(FEET));
        }
        return slot == EquipmentSlot.FEET ? feet : cloth;
    }
}
