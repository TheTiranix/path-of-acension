// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.List;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Persona con codos, rodillas, capa y pollera; los rasgos de raza (cuernos, alas, orejas...) estan en todos y se muestran segun quien sea. */
public class FactionNpcModel extends EntityModel<FactionNpcEntity> implements ArmedModel {
    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart armR;
    private final ModelPart armL;
    private final ModelPart foreR;
    private final ModelPart foreL;
    private final ModelPart legR;
    private final ModelPart legL;
    private final ModelPart shinR;
    private final ModelPart shinL;
    private final ModelPart robeR;
    private final ModelPart robeL;
    private final ModelPart cape;
    private final ModelPart horns;
    private final ModelPart ears;
    private final ModelPart halo;
    private final ModelPart wingR;
    private final ModelPart wingL;
    private final ModelPart tail;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final List<ModelPart> moving;
    /** Con pollera larga los pasos son cortos, para que las piernas no la atraviesen. */
    private final float stride;

    public FactionNpcModel(ModelPart baked) {
        root = baked.getChild("root");
        torso = root.getChild("torso");
        head = torso.getChild("head");
        armR = torso.getChild("arm_r");
        armL = torso.getChild("arm_l");
        foreR = armR.getChild("fore_r");
        foreL = armL.getChild("fore_l");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
        shinR = legR.getChild("shin_r");
        shinL = legL.getChild("shin_l");
        robeR = root.getChild("robe_r");
        robeL = root.getChild("robe_l");
        cape = torso.getChild("cape");
        horns = head.getChild("horns");
        ears = head.getChild("ears");
        halo = head.getChild("halo");
        wingR = torso.getChild("wing_r");
        wingL = torso.getChild("wing_l");
        tail = torso.getChild("tail");
        tail2 = tail.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        moving = List.of(torso, head, armR, armL, foreR, foreL, legR, legL, shinR, shinL, robeR, robeL, cape, halo, wingR, wingL, tail, tail2, tail3);
        float[] hem = {0.0F};
        robeR.visit(new PoseStack(), (pose, path, index, cube) -> hem[0] = Math.max(hem[0], cube.maxY));
        stride = hem[0] > 8.5F ? 0.4F : 1.0F;
    }

    @Override
    public void setupAnim(FactionNpcEntity npc, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        moving.forEach(ModelPart::resetPose);
        Kingdom.People people = npc.getPeople();
        horns.visible = tail.visible = people == Kingdom.People.DEMON;
        halo.visible = wingR.visible = wingL.visible = people == Kingdom.People.ANGEL;
        ears.visible = people == Kingdom.People.ELF;

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        float amount = Math.min(1.0F, limbSwingAmount);
        float step = Mth.cos(limbSwing * 0.6662F) * amount;
        float lift = Mth.sin(limbSwing * 0.6662F) * amount * stride;
        legR.xRot = robeR.xRot = step * 1.1F * stride;
        legL.xRot = robeL.xRot = -step * 1.1F * stride;
        shinR.xRot = Math.max(0.0F, lift) * 0.9F;
        shinL.xRot = Math.max(0.0F, -lift) * 0.9F;

        float breath = Mth.sin(age * 0.067F) * 0.03F;
        armR.xRot = -step * 0.8F + breath;
        armL.xRot = step * 0.8F - breath;
        armR.zRot = 0.09F + breath;
        armL.zRot = -0.09F - breath;
        foreR.xRot = -0.12F - amount * 0.35F;
        foreL.xRot = -0.12F - amount * 0.35F;
        if (npc.isGuard()) {
            foreR.xRot -= 0.3F;
        }
        if (npc.isAggressive()) {
            armR.xRot -= 0.7F;
        }
        if (attackTime > 0.0F) {
            float swing = Mth.sin(attackTime * Mth.PI);
            torso.yRot = Mth.sin(Mth.sqrt(attackTime) * Mth.TWO_PI) * 0.2F;
            armR.xRot -= swing * 1.3F;
            foreR.xRot += swing * 0.3F;
        }
        if (riding) {
            legR.xRot = legL.xRot = robeR.xRot = robeL.xRot = -1.4F;
            legR.yRot = robeR.yRot = 0.25F;
            legL.yRot = robeL.yRot = -0.25F;
            shinR.xRot = shinL.xRot = 1.1F;
        }

        cape.xRot = 0.06F + amount * 0.55F + breath;
        float flap = 0.35F + Mth.sin(age * 0.06F) * 0.1F;
        wingR.yRot = flap;
        wingL.yRot = -flap;
        halo.y += Mth.sin(age * 0.07F) * 0.3F;
        tail.yRot = Mth.sin(age * 0.08F) * 0.18F;
        tail2.yRot = Mth.sin(age * 0.08F - 0.8F) * 0.25F;
        tail3.yRot = Mth.sin(age * 0.08F - 1.6F) * 0.3F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        boolean right = side == HumanoidArm.RIGHT;
        root.translateAndRotate(pose);
        torso.translateAndRotate(pose);
        (right ? armR : armL).translateAndRotate(pose);
        (right ? foreR : foreL).translateAndRotate(pose);
        // ItemInHandLayer cuenta desde el hombro de un humanoide de vanilla
        pose.translate((right ? 1.0F : -1.0F) / 16.0F, -4.0F / 16.0F, 0.0F);
    }
}
