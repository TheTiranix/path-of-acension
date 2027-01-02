// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** La cara de espanto del que se esta volviendo siervo: los ojos en blanco y la boca abierta, encima de la suya. */
final class HorrorLayer extends RenderLayer<FactionNpcEntity, FactionNpcModel> {
    private static final ResourceLocation[] FACES = {face("horror_1"), face("horror_2")};

    HorrorLayer(RenderLayerParent<FactionNpcEntity, FactionNpcModel> parent) {
        super(parent);
    }

    private static ResourceLocation face(String name) {
        return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/npc/" + name + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, FactionNpcEntity npc, float limbSwing, float amount, float partialTick, float age, float yaw, float pitch) {
        if (npc.pastime() == FactionNpcEntity.Pastime.HORROR && !npc.isInvisible()) {
            renderColoredCutoutModel(getParentModel(), FACES[npc.tickCount / 3 % FACES.length], pose, buffers, light, npc, 1.0F, 1.0F, 1.0F);
        }
    }
}
