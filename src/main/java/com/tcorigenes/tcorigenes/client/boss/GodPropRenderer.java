// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.boss.GodProp;
import com.tcorigenes.tcorigenes.client.hell.GlowLayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Lo que tiran los dioses (GodProp): apunta para donde va. Lo que queda colgado crece hasta su tamaño. */
public class GodPropRenderer extends GeoEntityRenderer<GodProp> {
    /** A que altura del modelo esta el centro de los que vuelan. */
    private static final double MIDDLE = 5.0 / 16.0;

    public GodPropRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(GodProp prop) {
                return ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/god_" + prop.kind() + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(GodProp prop) {
                return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/god/" + prop.kind() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(GodProp prop) {
                return ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/god_" + prop.kind() + ".animation.json");
            }
        });
        addRenderLayer(new GlowLayer<>(this));
    }

    @Override
    public void render(GodProp prop, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        Vec3 way = prop.getDeltaMovement();
        if (prop.sprouts()) {
            pose.mulPose(Axis.YP.rotationDegrees(prop.getId() * 67.0F)); // para que no salgan todas iguales
            pose.scale(prop.size(), prop.size(), prop.size());
        } else if (way.lengthSqr() < 1.0E-4) {
            float size = 2.0F * Math.min(1.0F, (prop.tickCount + partialTick) / 20.0F);
            pose.translate(0.0, 2.0, 0.0);
            pose.scale(size, size, size);
            pose.translate(0.0, -2.0, 0.0); // el centro del orbe esta a dos bloques
        } else {
            pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(way.x, way.z)) + 180.0F));
            pose.mulPose(Axis.XP.rotationDegrees((float) Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()))));
            float size = prop.comesBack() ? 1.0F : 1.5F * prop.size(); // la espada de Pater es la misma que tenia en la mano
            pose.scale(size, size, size);
            pose.translate(0.0, -MIDDLE, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F)); // GeckoLib gira media vuelta a todo lo que dibuja
        }
        super.render(prop, yaw, partialTick, pose, buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
