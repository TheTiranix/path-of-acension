// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.faction.siege.HeavyBoltEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HeavyBoltRenderer extends ArrowRenderer<HeavyBoltEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("tcorigenes", "textures/entity/projectiles/heavy_bolt.png");

    public HeavyBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HeavyBoltEntity bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.scale(1.7F, 1.7F, 1.7F);
        super.render(bolt, yaw, partial, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HeavyBoltEntity bolt) {
        return TEXTURE;
    }
}
