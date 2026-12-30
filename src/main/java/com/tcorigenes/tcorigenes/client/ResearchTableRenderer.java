// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.block.ResearchTableBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Lo que se esta investigando flota sobre la mesa y gira despacio. */
public class ResearchTableRenderer implements BlockEntityRenderer<ResearchTableBlockEntity> {
    private final ItemRenderer items;

    public ResearchTableRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ResearchTableBlockEntity table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (table.item().isEmpty() || table.getLevel() == null) {
            return;
        }
        float time = table.getLevel().getGameTime() % 24000L + partial;
        pose.pushPose();
        pose.translate(0.5F, 1.16F + Mth.sin(time * 0.08F) * 0.04F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2.0F));
        pose.scale(0.55F, 0.55F, 0.55F);
        items.renderStatic(table.item(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, table.getLevel(), 0);
        pose.popPose();
    }
}
