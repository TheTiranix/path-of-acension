// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.hell;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.dream.HombreAlargadoEntity;
import com.tcorigenes.tcorigenes.hell.HellShape;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.GeoBone;

/** El Hombre Alargado. Las manchas grises se prenden, se apagan y se corren de lugar de a una: nunca se termina de saber cual es la cara, ni si esta en la cabeza. */
public class AlargadoRenderer extends GuardianRenderer<HombreAlargadoEntity> {
    public AlargadoRenderer(EntityRendererProvider.Context context) {
        super(context, "hombre_alargado", 1.0F);
    }

    @Override
    public void renderRecursively(PoseStack pose, HombreAlargadoEntity entity, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick, int light,
            int overlay, float red, float green, float blue, float alpha) {
        if (!bone.getName().startsWith("mancha")) {
            super.renderRecursively(pose, entity, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
            return;
        }
        int name = bone.getName().hashCode(), every = entity.phase() == HombreAlargadoEntity.Phase.RUSH ? 5 : 26 + Math.floorMod(name, 23);
        int s = HellShape.hash(name, entity.getId(), (entity.tickCount + Math.floorMod(name, 97)) / every);
        if (HellShape.rand(s, 1) < 0.46) {
            return;
        }
        float size = 0.75F + 0.75F * (float) HellShape.rand(s, 2);
        pose.pushPose();
        pose.translate((HellShape.rand(s, 3) - 0.5) * 0.11, (HellShape.rand(s, 4) - 0.5) * 0.13, 0.0);
        pose.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
        pose.scale(size, size * (0.8F + 0.5F * (float) HellShape.rand(s, 5)), 1.0F);
        pose.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
        super.renderRecursively(pose, entity, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
}
