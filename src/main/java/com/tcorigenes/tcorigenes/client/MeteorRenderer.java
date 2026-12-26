// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.client.hell.GlowLayer;
import com.tcorigenes.tcorigenes.realm.MeteorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** El meteorito (tools/realm_models/meteorito.bbmodel): la punta para donde cae, y gira sobre si mismo. */
public class MeteorRenderer extends GeoEntityRenderer<MeteorEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/meteorito.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/meteorito.png");

    public MeteorRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(MeteorEntity meteor) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(MeteorEntity meteor) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(MeteorEntity meteor) {
                return null; // gira solo, aca abajo
            }
        });
        addRenderLayer(new GlowLayer<>(this));
    }

    @Override
    protected void applyRotations(MeteorEntity meteor, PoseStack pose, float age, float bodyYaw, float partialTick) {
        Vec3 way = meteor.getDeltaMovement().lengthSqr() < 1.0E-6 ? new Vec3(0, -1, 0) : meteor.getDeltaMovement().normalize();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), new Vector3f((float) way.x, (float) way.y, (float) way.z)));
        pose.mulPose(new Quaternionf().rotationY(age * 0.22F));
        float size = meteor.size();
        pose.scale(size, size, size);
        pose.translate(0.0F, -0.5F, 0.0F); // el centro del modelo esta a medio bloque del suelo
    }
}
