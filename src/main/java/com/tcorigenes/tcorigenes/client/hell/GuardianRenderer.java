// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.tcorigenes.tcorigenes.hell.Guardian;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Cerbero, Minos y Alecto: modelo, animaciones y textura con el nombre de cada uno (tools/hell_models). */
public class GuardianRenderer extends GeoEntityRenderer<Guardian> {
    public GuardianRenderer(EntityRendererProvider.Context context, String name, float scale) {
        super(context, new GeoModel<>() {
            private final ResourceLocation model = ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/" + name + ".geo.json");
            private final ResourceLocation animation = ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/" + name + ".animation.json");
            private final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/hell/" + name + ".png");

            @Override
            public ResourceLocation getModelResource(Guardian entity) {
                return model;
            }

            @Override
            public ResourceLocation getAnimationResource(Guardian entity) {
                return animation;
            }

            @Override
            public ResourceLocation getTextureResource(Guardian entity) {
                return texture;
            }
        });
        withScale(scale);
        addRenderLayer(new GlowLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(Guardian entity) {
        return 0.0F; // no se cae de costado: cada uno tiene su propia muerte
    }

    @Override
    public boolean shouldShowName(Guardian entity) {
        return false;
    }
}
