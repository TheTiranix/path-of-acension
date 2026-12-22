// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.hell.BarcaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** La barca del jugador: comparte animaciones y textura con la de Caronte. */
public class BarcaRenderer extends GeoEntityRenderer<BarcaEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/barca_de_caronte.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/hell/caronte.png");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/caronte.animation.json");

    public BarcaRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(BarcaEntity boat) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(BarcaEntity boat) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(BarcaEntity boat) {
                return ANIMATION;
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** GeckoLib solo gira a los seres vivos. Ademas la sube un poco: la caja flota casi a ras del liquido. */
    @Override
    protected void applyRotations(BarcaEntity boat, PoseStack pose, float age, float bodyYaw, float partialTick) {
        pose.translate(0.0F, 0.2F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, boat.yRotO, boat.getYRot())));
    }
}
