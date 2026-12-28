// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.Blueprint.Job;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** La ropa del oficio sobre la del reino: tabardo, bolso y cofia del medico; delantal de cuero, cinto con martillo y gorra del constructor; tunica y sombrero del mago, del color del reino. */
final class JobLayer extends RenderLayer<FactionNpcEntity, FactionNpcModel> {
    private static final ResourceLocation HEALER = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/npc/oficio_medico.png");
    private static final ResourceLocation BUILDER = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/npc/oficio_constructor.png");
    private static final CubeDeformation SNUG = new CubeDeformation(0.25F);
    private static final ResourceLocation MAGE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/npc/oficio_mago.png");
    private final ModelPart healer;
    private final ModelPart mage;
    private final ModelPart builder;

    JobLayer(RenderLayerParent<FactionNpcEntity, FactionNpcModel> parent) {
        super(parent);
        // las medidas de cada cubo estan tambien en tools/gen_job_outfits.py, que pinta las texturas
        healer = bake(CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -11.5F, -3.3F, 8, 16, 1)
                        .texOffs(20, 0).addBox(-4.0F, -11.5F, 2.4F, 8, 16, 1)
                        .texOffs(0, 20).addBox(-4.5F, -1.5F, -3.5F, 9, 2, 7)
                        .texOffs(34, 20).addBox(4.3F, -0.5F, -2.0F, 2, 4, 4)
                        .texOffs(48, 20).addBox(-5.6F, -0.8F, -1.6F, 1, 3, 1)
                        .texOffs(54, 20).addBox(-5.6F, -0.8F, 0.4F, 1, 3, 1),
                CubeListBuilder.create().texOffs(0, 34).addBox(-4.5F, -8.6F, -4.5F, 9, 4, 9, SNUG));
        mage = bake(CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -11.6F, -3.4F, 9, 19, 1)
                        .texOffs(20, 0).addBox(-4.5F, -11.6F, 2.5F, 9, 19, 1)
                        .texOffs(40, 0).addBox(-4.6F, -1.8F, -3.6F, 1, 9, 7)
                        .texOffs(40, 0).addBox(3.6F, -1.8F, -3.6F, 1, 9, 7)
                        .texOffs(0, 20).addBox(-4.6F, -2.0F, -3.7F, 9, 2, 7),
                CubeListBuilder.create().texOffs(0, 30).addBox(-6.0F, -8.4F, -6.0F, 12, 1, 12)
                        .texOffs(0, 44).addBox(-3.9F, -12.2F, -3.9F, 8, 4, 8)
                        .texOffs(32, 44).addBox(-2.4F, -16.0F, -1.6F, 5, 4, 5)
                        .texOffs(52, 44).addBox(-1.0F, -18.6F, 0.8F, 2, 3, 2));
        builder = bake(CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -9.5F, -3.3F, 8, 15, 1)
                        .texOffs(0, 20).addBox(-4.5F, -1.5F, -3.5F, 9, 2, 7)
                        .texOffs(34, 20).addBox(-6.3F, -0.6F, -1.5F, 2, 3, 3)
                        .texOffs(46, 20).addBox(4.7F, -1.0F, -0.5F, 1, 6, 1)
                        .texOffs(20, 0).addBox(4.2F, -2.6F, -2.0F, 2, 2, 4),
                CubeListBuilder.create().texOffs(0, 34).addBox(-4.5F, -8.6F, -4.5F, 9, 3, 9, SNUG)
                        .texOffs(0, 48).addBox(-4.0F, -6.3F, -7.4F, 8, 1, 3));
    }

    /** El color de la tela de los magos de cada reino. */
    private static int cloth(Kingdom kingdom) {
        return switch (kingdom) {
            case PATER_1 -> 0x4A6BD6;
            case PATER_2 -> 0xE8DDB0;
            case FILIS -> 0xE08DB2;
            case DEIROS_1 -> 0xD18B3C;
            case DEIROS_2 -> 0xB3242E;
            case LUNA -> 0x6F5CD0;
            case MEIDRIS_1 -> 0x5A9A46;
            case MEIDRIS_2 -> 0x8CCB9C;
            case HEREJE -> 0x5E88A0;
            case NYTHROS_1 -> 0x2F8A96;
            case NYTHROS_2 -> 0x6A4DB4;
            case TEMPO -> 0xC9A24B;
        };
    }

    private static ModelPart bake(CubeListBuilder torso, CubeListBuilder head) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("torso", torso, PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("head", head, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, FactionNpcEntity npc, float limbSwing, float limbSwingAmount,
                       float partialTick, float age, float headYaw, float headPitch) {
        if (npc.isInvisible() || npc.job() != Job.HEALER && npc.job() != Job.BUILDER && npc.job() != Job.MAGE) {
            return;
        }
        Job job = npc.job();
        ModelPart outfit = job == Job.HEALER ? healer : job == Job.MAGE ? mage : builder;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(job == Job.HEALER ? HEALER : job == Job.MAGE ? MAGE : BUILDER));
        int color = job == Job.MAGE ? cloth(npc.getKingdom()) : 0xFFFFFF;
        float r = (color >> 16 & 255) / 255.0F;
        float g = (color >> 8 & 255) / 255.0F;
        float b = (color & 255) / 255.0F;
        int overlay = LivingEntityRenderer.getOverlayCoords(npc, 0.0F);
        pose.pushPose();
        getParentModel().toTorso(pose);
        outfit.getChild("torso").render(pose, buffer, light, overlay, r, g, b, 1.0F);
        getParentModel().toHead(pose);
        outfit.getChild("head").render(pose, buffer, light, overlay, r, g, b, 1.0F);
        pose.popPose();
    }
}
