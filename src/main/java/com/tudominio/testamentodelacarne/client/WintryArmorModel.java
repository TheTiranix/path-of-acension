// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** La forma de una armadura comun, que se ve igual de noche: los filos de hielo brillan, como los de fuego de la fiery. */
public class WintryArmorModel extends HumanoidModel<LivingEntity> {
    public WintryArmorModel(EquipmentSlot slot) {
        super(Minecraft.getInstance().getEntityModels().bakeLayer(slot == EquipmentSlot.LEGS ? ModelLayers.PLAYER_INNER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR));
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderToBuffer(pose, buffer, LightTexture.FULL_BRIGHT, overlay, red, green, blue, alpha);
    }
}
