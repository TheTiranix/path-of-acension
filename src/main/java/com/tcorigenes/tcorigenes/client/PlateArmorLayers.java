// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERADO por tools/armor_models/placas.py: las cajas de los cascos de black steel y arcane steel y de la armadura de dark metal. */
final class PlateArmorLayers {
    private PlateArmorLayers() {
    }

    static LayerDefinition helm() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("casquete", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.8F)), PartPose.ZERO);
        head.addOrReplaceChild("cresta", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -9.8F, -5.0F, 1.0F, 2.0F, 10.0F), PartPose.ZERO);
        head.addOrReplaceChild("nariz", CubeListBuilder.create().texOffs(54, 0).addBox(-0.5F, -8.2F, -5.75F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.15F)), PartPose.ZERO);
        head.addOrReplaceChild("frente", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -1.4F, -0.5F, 9.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -6.0F, -5.0F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("nuca", CubeListBuilder.create().texOffs(20, 16).addBox(-4.5F, 0.0F, -0.4F, 9.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.4F, 4.0F, 0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("pomulo_der", CubeListBuilder.create().texOffs(0, 20).addBox(-1.0F, -1.6F, -1.4F, 2.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(-4.3F, -2.0F, -4.0F, 0.0F, -0.1F, 0.0F));
        head.addOrReplaceChild("aleta_der", CubeListBuilder.create().texOffs(24, 20).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(-5.2F, -5.0F, -2.0F, 0.3F, -0.12F, 0.0F));
        head.addOrReplaceChild("pomulo_izq", CubeListBuilder.create().texOffs(12, 20).mirror().addBox(-1.0F, -1.6F, -1.4F, 2.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(4.3F, -2.0F, -4.0F, 0.0F, 0.1F, 0.0F));
        head.addOrReplaceChild("aleta_izq", CubeListBuilder.create().texOffs(24, 20).mirror().addBox(-0.5F, -2.0F, 0.0F, 1.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(5.2F, -5.0F, -2.0F, 0.3F, 0.12F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition darkMetal() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("casquete", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.8F)), PartPose.ZERO);
        head.addOrReplaceChild("cresta", CubeListBuilder.create().texOffs(32, 0).addBox(-0.5F, -9.8F, -5.0F, 1.0F, 2.0F, 10.0F), PartPose.ZERO);
        head.addOrReplaceChild("nariz", CubeListBuilder.create().texOffs(54, 0).addBox(-0.5F, -8.2F, -5.75F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.15F)), PartPose.ZERO);
        head.addOrReplaceChild("frente", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -1.4F, -0.5F, 9.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -6.0F, -5.0F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("nuca", CubeListBuilder.create().texOffs(20, 16).addBox(-4.5F, 0.0F, -0.4F, 9.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.4F, 4.0F, 0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("pomulo_der", CubeListBuilder.create().texOffs(0, 20).addBox(-1.0F, -1.6F, -1.4F, 2.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(-4.3F, -2.0F, -4.0F, 0.0F, -0.1F, 0.0F));
        head.addOrReplaceChild("pomulo_izq", CubeListBuilder.create().texOffs(12, 20).mirror().addBox(-1.0F, -1.6F, -1.4F, 2.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(4.3F, -2.0F, -4.0F, 0.0F, 0.1F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild("peto", CubeListBuilder.create().texOffs(0, 28).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.9F)), PartPose.ZERO);
        body.addOrReplaceChild("pecho", CubeListBuilder.create().texOffs(24, 30).addBox(-3.5F, 0.0F, -0.5F, 7.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, -3.2F, -0.06F, 0.0F, 0.0F));
        PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        right_arm.addOrReplaceChild("manga", CubeListBuilder.create().texOffs(0, 44).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.8F)), PartPose.ZERO);
        right_arm.addOrReplaceChild("hombrera", CubeListBuilder.create().texOffs(40, 28).addBox(-3.8F, -1.6F, -3.0F, 5.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.14F));
        PartDefinition left_arm = root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        left_arm.addOrReplaceChild("manga", CubeListBuilder.create().texOffs(0, 44).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.8F)), PartPose.ZERO);
        left_arm.addOrReplaceChild("hombrera", CubeListBuilder.create().texOffs(40, 28).mirror().addBox(-1.2F, -1.6F, -3.0F, 5.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.14F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        right_leg.addOrReplaceChild("bota", CubeListBuilder.create().texOffs(16, 44).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.9F)), PartPose.ZERO);
        right_leg.addOrReplaceChild("puntera", CubeListBuilder.create().texOffs(40, 40).addBox(-2.0F, 9.6F, -3.9F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.35F)), PartPose.ZERO);
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        left_leg.addOrReplaceChild("bota", CubeListBuilder.create().texOffs(16, 44).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.9F)), PartPose.ZERO);
        left_leg.addOrReplaceChild("puntera", CubeListBuilder.create().texOffs(40, 40).mirror().addBox(-2.0F, 9.6F, -3.9F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.35F)), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }
}
