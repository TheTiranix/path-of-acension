// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.tcorigenes.tcorigenes.hell.CaronteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Caronte y su barca son un solo modelo (tools/hell_models): el gira parado en la popa y, cuando se la rompen, la barca deja de dibujarse. */
public class CaronteRenderer extends GeoEntityRenderer<CaronteEntity> {
    public CaronteRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        withScale(3.0F);
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(CaronteEntity entity) {
        return 0.0F; // no se cae de costado: tiene su propia muerte
    }

    @Override
    public boolean shouldShowName(CaronteEntity entity) {
        return false;
    }

    private static final class Model extends GeoModel<CaronteEntity> {
        @Override
        public ResourceLocation getModelResource(CaronteEntity entity) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/caronte.geo.json");
        }

        @Override
        public ResourceLocation getAnimationResource(CaronteEntity entity) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/caronte.animation.json");
        }

        @Override
        public ResourceLocation getTextureResource(CaronteEntity entity) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/hell/caronte.png");
        }

        @Override
        public void setCustomAnimations(CaronteEntity entity, long instance, AnimationState<CaronteEntity> state) {
            boolean boat = entity.onBoat();
            getBone("barca").ifPresent(bone -> bone.setHidden(!boat));
            getBone("caronte").ifPresent(bone -> {
                bone.setRotY(state.getData(DataTickets.ENTITY_MODEL_DATA).netHeadYaw() * Mth.DEG_TO_RAD);
                bone.setPosZ(boat ? 0.0F : -26.0F); // sin barca, su lugar es el centro
            });
        }
    }
}
