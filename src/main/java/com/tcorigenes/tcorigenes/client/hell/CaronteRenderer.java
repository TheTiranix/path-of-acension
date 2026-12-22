// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.tcorigenes.tcorigenes.hell.CaronteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Caronte y su barca son un solo modelo (tools/hell_models): el gira parado en la popa y, cuando se la rompen, la barca deja de dibujarse. */
public class CaronteRenderer extends GeoEntityRenderer<CaronteEntity> {
    public CaronteRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        withScale(3.0F);
        addRenderLayer(new GlowLayer<>(this));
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
        /** Lo que sube el piso de la barca (hull, en caronte.py) respecto de donde esta modelado el. */
        private static final float DECK = 2.2F;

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
            float net = state.getData(DataTickets.ENTITY_MODEL_DATA).netHeadYaw() * Mth.DEG_TO_RAD, apart = entity.apart(state.getPartialTick());
            Vec3 lean = entity.lean(state.getPartialTick()).scale(0.75 * apart);
            getBone("barca").ifPresent(bone -> bone.setHidden(!entity.onBoat()));
            getBone("caronte").ifPresent(bone -> { // sobre la barca gira entero; sin ella, primero la cabeza, despues el torso y al final el resto
                bone.setRotY(net * (1.0F - apart));
                bone.setPosY(DECK * (1.0F - apart));
                bone.setPosZ(-26.0F * apart); // sin barca, su lugar es el centro
                bone.setRotX((float) -lean.z); // se inclina hacia donde va
                bone.setRotZ((float) lean.x);
            });
            getBone("torso").ifPresent(bone -> bone.setRotY(bone.getRotY() + net * 0.45F * apart));
            getBone("cabeza").ifPresent(bone -> bone.setRotY(bone.getRotY() + net * 0.55F * apart));
        }
    }
}
