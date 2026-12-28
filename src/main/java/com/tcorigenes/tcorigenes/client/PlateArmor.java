// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Los modelos de placas (tools/armor_models/placas.py): el casco de black steel y arcane steel, y la armadura de dark metal, que es de Born in Chaos. */
@Mod.EventBusSubscriber(modid = "tcorigenes", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlateArmor {
    public static final String DARK_METAL_TEXTURE = "testamentodelacarne:textures/models/armor/dark_metal_plate.png";
    private static final ModelLayerLocation HELM = layer("helm"), DARK_METAL = layer("dark_metal");
    private static HumanoidModel<LivingEntity> helm, darkMetal;
    /** La primal divine usa el modelo original del dark metal: mientras lo pide, no se cambia. */
    private static boolean original;

    private PlateArmor() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("tcorigenes", "plate_armor"), name);
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HELM, PlateArmorLayers::helm);
        event.registerLayerDefinition(DARK_METAL, PlateArmorLayers::darkMetal);
    }

    /** Con los recursos recargados, los modelos se hornean de nuevo. */
    @SubscribeEvent
    public static void onBake(EntityRenderersEvent.AddLayers event) {
        helm = null;
        darkMetal = null;
    }

    private static HumanoidModel<LivingEntity> bake(ModelLayerLocation layer) {
        return new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
    }

    public static HumanoidModel<?> helm() {
        if (helm == null) {
            helm = bake(HELM);
        }
        return helm;
    }

    public static HumanoidModel<?> darkMetal() {
        if (darkMetal == null) {
            darkMetal = bake(DARK_METAL);
        }
        return darkMetal;
    }

    public static boolean replacesDarkMetal() {
        return !original;
    }

    public static <T> T withOriginal(Supplier<T> ask) {
        original = true;
        try {
            return ask.get();
        } finally {
            original = false;
        }
    }
}
