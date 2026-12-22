// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Los habitantes del Infierno, menos Caronte: modelo, animaciones y textura con el nombre de cada uno (tools/hell_models). */
public class GuardianRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
    public GuardianRenderer(EntityRendererProvider.Context context, String name, float scale) {
        super(context, new GeoModel<>() {
            private final ResourceLocation model = ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/" + name + ".geo.json");
            private final ResourceLocation animation = ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/" + name + ".animation.json");
            private final ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/hell/" + name + ".png");

            @Override
            public ResourceLocation getModelResource(T entity) {
                return model;
            }

            @Override
            public ResourceLocation getAnimationResource(T entity) {
                return animation;
            }

            @Override
            public ResourceLocation getTextureResource(T entity) {
                return texture;
            }
        });
        withScale(scale);
        addRenderLayer(new GlowLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(T entity) {
        return 0.0F; // no se cae de costado: cada uno tiene su propia muerte
    }

    @Override
    public boolean shouldShowName(T entity) {
        return false;
    }
}
