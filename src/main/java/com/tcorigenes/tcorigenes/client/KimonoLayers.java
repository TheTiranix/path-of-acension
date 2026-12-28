// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERADO por tools/armor_models/kimono.py: las cajas de la capucha, la hakama y las getas del kimono inquietante. */
final class KimonoLayers {
    private KimonoLayers() {
    }

    static LayerDefinition cloth() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("capucha", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.75F)), PartPose.ZERO);
        head.addOrReplaceChild("visera", CubeListBuilder.create().texOffs(32, 0).addBox(-4.5F, -0.7F, -0.3F, 9.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, -5.0F, -0.16F, 0.0F, 0.0F));
        head.addOrReplaceChild("velo", CubeListBuilder.create().texOffs(32, 4).addBox(-4.5F, 0.0F, -0.3F, 9.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -2.6F, 4.0F, 0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("nudo", CubeListBuilder.create().texOffs(32, 12).addBox(-1.5F, -4.8F, 4.7F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        head.addOrReplaceChild("caida_der", CubeListBuilder.create().texOffs(0, 16).addBox(-0.5F, 0.0F, -2.6F, 1.0F, 5.0F, 6.0F), PartPose.offsetAndRotation(-5.0F, -2.4F, 0.0F, 0.0F, 0.0F, 0.1F));
        head.addOrReplaceChild("cinta_der", CubeListBuilder.create().texOffs(42, 12).addBox(-0.6F, 0.0F, -0.2F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, -3.6F, 5.4F, 0.22F, 0.0F, 0.16F));
        head.addOrReplaceChild("caida_izq", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-0.5F, 0.0F, -2.6F, 1.0F, 5.0F, 6.0F), PartPose.offsetAndRotation(5.0F, -2.4F, 0.0F, 0.0F, 0.0F, -0.1F));
        head.addOrReplaceChild("cinta_izq", CubeListBuilder.create().texOffs(42, 12).mirror().addBox(-0.4F, 0.0F, -0.2F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(1.0F, -3.6F, 5.4F, 0.22F, 0.0F, -0.16F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild("faja", CubeListBuilder.create().texOffs(0, 28).addBox(-4.0F, 8.6F, -2.0F, 8.0F, 4.0F, 4.0F, new CubeDeformation(0.55F)), PartPose.ZERO);
        body.addOrReplaceChild("moño", CubeListBuilder.create().texOffs(24, 28).addBox(-1.5F, 8.9F, -3.6F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.05F)), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        right_leg.addOrReplaceChild("pierna", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
        right_leg.addOrReplaceChild("vuelo", CubeListBuilder.create().texOffs(16, 36).addBox(-3.05F, 3.6F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        left_leg.addOrReplaceChild("pierna", CubeListBuilder.create().texOffs(0, 36).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.45F)), PartPose.ZERO);
        left_leg.addOrReplaceChild("vuelo", CubeListBuilder.create().texOffs(16, 36).mirror().addBox(-1.95F, 3.6F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.3F)), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition feet() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        right_leg.addOrReplaceChild("tabi", CubeListBuilder.create().texOffs(0, 50).addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.32F)), PartPose.ZERO);
        right_leg.addOrReplaceChild("suela", CubeListBuilder.create().texOffs(16, 50).addBox(-2.75F, 11.0F, -3.4F, 5.0F, 1.0F, 7.0F), PartPose.ZERO);
        right_leg.addOrReplaceChild("tira", CubeListBuilder.create().texOffs(40, 50).addBox(-2.0F, 10.0F, -3.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.12F)), PartPose.ZERO);
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
        left_leg.addOrReplaceChild("tabi", CubeListBuilder.create().texOffs(0, 50).mirror().addBox(-2.0F, 6.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.32F)), PartPose.ZERO);
        left_leg.addOrReplaceChild("suela", CubeListBuilder.create().texOffs(16, 50).mirror().addBox(-2.25F, 11.0F, -3.4F, 5.0F, 1.0F, 7.0F), PartPose.ZERO);
        left_leg.addOrReplaceChild("tira", CubeListBuilder.create().texOffs(40, 50).mirror().addBox(-2.0F, 10.0F, -3.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.12F)), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }
}
