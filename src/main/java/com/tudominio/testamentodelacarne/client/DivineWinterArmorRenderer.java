// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.tudominio.testamentodelacarne.DivineWinterArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** Dibuja la Divine Winter Armor: placas con filo de oro y cristales de hielo que brillan. */
public class DivineWinterArmorRenderer extends GeoArmorRenderer<DivineWinterArmorItem> {
    private static final ResourceLocation MODEL = new ResourceLocation("testamentodelacarne", "geo/divine_winter.geo.json");

    public DivineWinterArmorRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(DivineWinterArmorItem item) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(DivineWinterArmorItem item) {
                return DivineWinterArmorItem.TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(DivineWinterArmorItem item) {
                return null; // no tiene animaciones de archivo
            }
        });
        addRenderLayer(new ArmorGlowLayer<>(this));
    }
}
