// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;

/** La armadura puesta: la capa de vanilla, que sirve para todos los mods, sobre el humanoide del que toma la pose el guardia (ver FactionNpcModel). */
final class NpcArmorLayer extends RenderLayer<FactionNpcEntity, FactionNpcModel> {
    private final HumanoidArmorLayer<FactionNpcEntity, HumanoidModel<FactionNpcEntity>, HumanoidArmorModel<FactionNpcEntity>> armor;

    NpcArmorLayer(RenderLayerParent<FactionNpcEntity, FactionNpcModel> parent, HumanoidModel<FactionNpcEntity> body, ModelManager models) {
        super(parent);
        armor = new HumanoidArmorLayer<>(new RenderLayerParent<>() {
            @Override
            public HumanoidModel<FactionNpcEntity> getModel() {
                return body;
            }

            @Override
            public ResourceLocation getTextureLocation(FactionNpcEntity npc) {
                return parent.getTextureLocation(npc);
            }
        }, suit(0.5F), suit(1.0F), models);
    }

    private static HumanoidArmorModel<FactionNpcEntity> suit(float inflate) {
        return new HumanoidArmorModel<>(LayerDefinition.create(HumanoidArmorModel.createBodyLayer(new CubeDeformation(inflate)), 64, 32).bakeRoot());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, FactionNpcEntity npc, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        if (npc.isGuard()) {
            armor.render(pose, buffers, light, npc, limbSwing, limbSwingAmount, partialTick, age, headYaw, headPitch);
        }
    }
}
