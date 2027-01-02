// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.client;

import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import java.util.List;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Persona con codos, rodillas, capa y pollera; los rasgos de raza (cuernos, alas, orejas...) estan en todos y se muestran segun quien sea. */
public class FactionNpcModel extends EntityModel<FactionNpcEntity> implements ArmedModel {
    /** El humanoide de vanilla del que toman la pose los guardias; uno solo para todos los modelos. */
    private final HumanoidModel<FactionNpcEntity> body;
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
    private final ModelPart lids;
    private final ModelPart wingR;
    private final ModelPart wingL;
    private final ModelPart tail;
    private final ModelPart tail2;
    private final ModelPart tail3;
    /** Las tres medidas de busto de las mujeres; los demas modelos no tienen. */
    private final List<ModelPart> busts;
    private final List<ModelPart> moving;
    /** Con pollera larga los pasos son cortos, para que las piernas no la atraviesen. */
    private final float stride;

    public FactionNpcModel(ModelPart baked, HumanoidModel<FactionNpcEntity> body) {
        this.body = body;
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
        lids = head.getChild("lids");
        wingR = torso.getChild("wing_r");
        wingL = torso.getChild("wing_l");
        tail = torso.getChild("tail");
        tail2 = tail.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        busts = torso.hasChild("bust1") ? List.of(torso.getChild("bust1"), torso.getChild("bust2"), torso.getChild("bust3")) : List.of();
        moving = List.of(torso, head, armR, armL, foreR, foreL, legR, legL, shinR, shinL, robeR, robeL, cape, halo, wingR, wingL, tail, tail2, tail3);
        float[] hem = {0.0F};
        robeR.visit(new PoseStack(), (pose, path, index, cube) -> hem[0] = Math.max(hem[0], cube.maxY));
        stride = hem[0] > 8.5F ? 0.4F : 1.0F;
    }

    @Override
    public void setupAnim(FactionNpcEntity npc, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        moving.forEach(ModelPart::resetPose);
        root.resetPose();
        Kingdom.People people = npc.getPeople();
        horns.visible = tail.visible = people == Kingdom.People.DEMON;
        halo.visible = wingR.visible = wingL.visible = people == Kingdom.People.ANGEL;
        ears.visible = people == Kingdom.People.ELF;
        lids.visible = npc.isSleeping();
        // la pollera del uniforme es mas ancha que un pantalon de armadura: se asomaba por encima
        robeR.visible = robeL.visible = !npc.isGuard() || npc.getItemBySlot(EquipmentSlot.LEGS).isEmpty();
        int bust = npc.getUUID().hashCode() >>> 11 & 3; // 3: ninguna
        for (int i = 0; i < busts.size(); i++) {
            busts.get(i).visible = i == bust;
        }

        float breath = Mth.sin(age * 0.067F) * 0.03F;
        float amount = Math.min(1.0F, limbSwingAmount);
        if (npc.isGuard()) {
            poseGuard(npc, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        } else {
            poseCivilian(npc, limbSwing, amount, breath, headYaw, headPitch);
            if (npc.isTreating()) {
                poseTreating(age);
            } else if (npc.pastime() != FactionNpcEntity.Pastime.NONE) {
                posePastime(npc.pastime(), age);
            }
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

    /** El medico atendiendo: inclinado, con las dos manos adelante trabajando una despues de la otra. */
    private void poseTreating(float age) {
        float work = Mth.sin(age * 0.32F);
        torso.xRot = 0.28F;
        head.xRot += 0.2F;
        armR.xRot = -1.15F + work * 0.28F;
        armL.xRot = -1.15F - work * 0.28F;
        armR.yRot = -0.28F + work * 0.12F;
        armL.yRot = 0.28F + work * 0.12F;
        foreR.xRot = foreL.xRot = -0.45F;
    }

    /** Rezando va de rodillas con las manos juntas; en la fogata estira las palmas, y en el atril se inclina a leer. */
    private void posePastime(FactionNpcEntity.Pastime pastime, float age) {
        float sway = Mth.sin(age * 0.05F) * 0.03F;
        switch (pastime) {
            case PRAY -> {
                root.y += 5.6F;
                legR.xRot = legL.xRot = robeR.xRot = robeL.xRot = -0.06F;
                shinR.xRot = shinL.xRot = 1.5F;
                torso.xRot = 0.1F + sway;
                head.xRot = 0.42F + sway;
                head.yRot = 0.0F;
                armR.xRot = armL.xRot = -0.85F;
                armR.yRot = -0.42F;
                armL.yRot = 0.42F;
                foreR.xRot = foreL.xRot = -1.05F;
            }
            case WARM -> {
                armR.xRot = armL.xRot = -1.0F + sway * 2.0F;
                armR.yRot = -0.12F;
                armL.yRot = 0.12F;
                foreR.xRot = foreL.xRot = -0.35F;
                torso.xRot = 0.08F;
            }
            case READ -> {
                torso.xRot = 0.14F;
                head.xRot += 0.2F;
                armR.xRot = -0.75F;
                foreR.xRot = -0.75F + Math.max(0.0F, Mth.sin(age * 0.04F) - 0.9F) * 4.0F; // cada tanto da vuelta la hoja
                armL.xRot = -0.7F;
                foreL.xRot = -0.7F;
            }
            case HORROR -> { // se agarra la cabeza, se dobla y sacude todo el cuerpo
                float shake = Mth.sin(age * 2.6F) * 0.06F, heave = Mth.sin(age * 0.31F) * 0.12F;
                torso.xRot = -0.16F + heave;
                torso.zRot = shake;
                head.xRot = -0.55F + heave;
                head.yRot = Mth.sin(age * 1.9F) * 0.32F;
                head.zRot = Mth.sin(age * 2.3F) * 0.14F;
                armR.xRot = armL.xRot = -2.35F + shake;
                armR.yRot = 0.25F;
                armL.yRot = -0.25F;
                armR.zRot = -0.45F;
                armL.zRot = 0.45F;
                foreR.xRot = foreL.xRot = -1.45F + shake * 2.0F;
                legR.xRot = 0.18F + shake;
                legL.xRot = -0.16F - shake;
            }
            default -> {
            }
        }
    }

    private void poseCivilian(FactionNpcEntity npc, float limbSwing, float amount, float breath, float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        float step = Mth.cos(limbSwing * 0.6662F) * amount;
        float lift = Mth.sin(limbSwing * 0.6662F) * amount * stride;
        legR.xRot = robeR.xRot = step * 1.1F * stride;
        legL.xRot = robeL.xRot = -step * 1.1F * stride;
        shinR.xRot = Math.max(0.0F, lift) * 0.9F;
        shinL.xRot = Math.max(0.0F, -lift) * 0.9F;

        if (riding) {
            legR.xRot = legL.xRot = robeR.xRot = robeL.xRot = -1.35F;
            legR.yRot = robeR.yRot = 0.32F;
            legL.yRot = robeL.yRot = -0.32F;
            shinR.xRot = shinL.xRot = 0.9F;
        }

        armR.xRot = -step * 0.8F + breath;
        armL.xRot = step * 0.8F - breath;
        armR.zRot = 0.09F + breath;
        armL.zRot = -0.09F - breath;
        foreR.xRot = -0.12F - amount * 0.35F;
        foreL.xRot = -0.12F - amount * 0.35F;
        if (npc.isBaby()) { // los chicos corren con los brazos sueltos y la cabeza bamboleando
            armR.zRot += amount * 0.35F;
            armL.zRot -= amount * 0.35F;
            head.zRot = Mth.cos(limbSwing * 0.6662F) * amount * 0.06F;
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
    }

    @Override
    public void prepareMobModel(FactionNpcEntity npc, float limbSwing, float limbSwingAmount, float partialTick) {
        body.prepareMobModel(npc, limbSwing, limbSwingAmount, partialTick);
    }

    /**
     * Los guardias se mueven como un humanoide de vanilla: asi les sirven las armaduras de cualquier mod y los ataques y poses de Better Combat
     * (Better Mob Combat los aplica en HumanoidModel.setupAnim). Aca la cabeza y los brazos cuelgan del torso, y el torso gira en la cintura.
     */
    private void poseGuard(FactionNpcEntity npc, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        body.attackTime = attackTime;
        body.riding = riding;
        body.young = false;
        body.rightArmPose = npc.isArcher() && npc.isAggressive() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM;
        body.setupAnim(npc, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        Quaternionf turn = rotation(body.body);
        Vector3f waist = new Vector3f(0.0F, 12.0F, 0.0F).rotate(turn).add(body.body.x, body.body.y, body.body.z);
        torso.setPos(waist.x, waist.y - 24.0F, waist.z);
        torso.setRotation(body.body.xRot, body.body.yRot, body.body.zRot);
        Quaternionf back = turn.conjugate();
        hang(head, body.head, waist, back);
        hang(armR, body.rightArm, waist, back);
        hang(armL, body.leftArm, waist, back);
        for (ModelPart part : new ModelPart[] {legR, robeR}) {
            step(part, body.rightLeg, -1.9F);
        }
        for (ModelPart part : new ModelPart[] {legL, robeL}) {
            step(part, body.leftLeg, 1.9F);
        }
    }

    private static Quaternionf rotation(ModelPart part) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    private static void hang(ModelPart part, ModelPart from, Vector3f waist, Quaternionf back) {
        Vector3f at = new Vector3f(from.x, from.y, from.z).sub(waist).rotate(back);
        Vector3f angles = new Quaternionf(back).mul(rotation(from)).getEulerAnglesZYX(new Vector3f());
        part.setPos(at.x, at.y, at.z);
        part.setRotation(angles.x, angles.y, angles.z);
    }

    private static void step(ModelPart part, ModelPart from, float x) {
        part.x += from.x - x;
        part.y += from.y - 12.0F;
        part.z += from.z;
        part.setRotation(from.xRot, from.yRot, from.zRot);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        root.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }

    /** Para la ropa del oficio, que cuelga del torso y de la cabeza (ver JobLayer). Se llaman en ese orden. */
    void toTorso(PoseStack pose) {
        root.translateAndRotate(pose);
        torso.translateAndRotate(pose);
    }

    void toHead(PoseStack pose) {
        head.translateAndRotate(pose);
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
