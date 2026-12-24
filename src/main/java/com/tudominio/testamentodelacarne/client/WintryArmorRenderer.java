// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.tudominio.testamentodelacarne.WintryArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** Dibuja la armadura wintry: placas con filo de oro y cristales de hielo que brillan. */
public class WintryArmorRenderer extends GeoArmorRenderer<WintryArmorItem> {
    private static final ResourceLocation MODEL = new ResourceLocation("testamentodelacarne", "geo/wintry.geo.json");

    public WintryArmorRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(WintryArmorItem item) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(WintryArmorItem item) {
                return WintryArmorItem.TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(WintryArmorItem item) {
                return null; // no tiene animaciones de archivo
            }
        });
        addRenderLayer(new ArmorGlowLayer<>(this));
    }
}
