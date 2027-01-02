// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.Quadruped;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** El cuerpo de la rata humana: encorvada en dos patas o corriendo en cuatro, con los brazos y las piernas finitos y patas de rata en lugar de manos y pies. */
public final class RatPose {
    /** Lo finos que son los brazos y las piernas al lado del cuerpo. */
    public static final float LIMB = 0.5F;
    private static final ResourceLocation PAWS = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "geo/rata_patas.geo.json");
    private static final ResourceLocation PAWS_TEXTURE = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/rata_patas.png");
    /** En cuatro patas: el alto de los hombros y de la cadera (el suelo es 24) y lo que se acortan las patas. */
    private static final float SHOULDER = 15.6F, HIP = 15.2F, FRONT = 0.70F, BACK = 0.72F;

    private RatPose() {
    }

    /** En las cuatro, y no levantada en dos patas para usar las manos. */
    public static boolean isDown(Player player) {
        return Quadruped.walks(player, player.getPose()) && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying() && !player.swinging && !player.isUsingItem();
    }

    /** Al terminar setupAnim. */
    public static void pose(LivingEntity entity, PlayerModel<?> model, float limbSwing, float limbSwingAmount, float age, float headPitch) {
        if (!(entity instanceof Player player) || ClientRaceData.get(player.getUUID()) != Race.RATA) {
            return;
        }
        if (isDown(player)) {
            run(player, model, limbSwing, Math.min(1.0F, limbSwingAmount), age, headPitch);
        } else if (!model.crouching && !model.riding && !player.isVisuallySwimming() && !player.isFallFlying() && !player.isSleeping()) {
            hunch(model);
        } else {
            return;
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
    }

    /** Con la espalda doblada hacia adelante, las rodillas flojas y la cabeza metida entre los hombros. */
    private static void hunch(PlayerModel<?> model) {
        model.body.xRot += 0.46F;
        model.body.y += 2.6F;
        model.body.z -= 1.6F;
        model.head.y += 3.0F;
        model.head.z -= 2.8F;
        for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
            arm.y += 2.6F;
            arm.z -= 1.6F;
            arm.xRot -= 0.22F;
        }
        for (ModelPart leg : new ModelPart[] {model.rightLeg, model.leftLeg}) {
            leg.z += 3.2F;
            leg.y += 0.1F;
        }
    }

    /**
     * En cuatro patas. Al paso mueve las patas en diagonal, como al trotar; a fondo galopa: las dos de adelante casi juntas, las dos de atras casi juntas y el lomo que se dobla y se estira entre medio.
     */
    private static void run(Player player, PlayerModel<?> model, float limbSwing, float amount, float age, float headPitch) {
        float gallop = player.isSprinting() ? 1.0F : 0.0F, beat = limbSwing * Mth.lerp(gallop, 1.15F, 0.95F), breath = Mth.sin(age * 0.11F) * 0.10F * (1.0F - amount);
        float stretch = Mth.sin(beat + 0.6F) * amount * gallop, bob = (Math.abs(Mth.sin(beat)) * 0.5F * (1.0F - gallop) + Math.max(0.0F, Mth.sin(beat + 1.4F)) * 2.2F * gallop) * amount;
        float shoulder = SHOULDER - bob - breath, hip = HIP - bob * 0.8F + stretch * 0.8F, along = 11.6F + stretch * 0.9F, tilt = (hip - shoulder) / along;
        boolean sneaks = player.isCrouching();
        if (sneaks) { // agazapada, con la panza cerca del suelo
            shoulder += 2.4F;
            hip += 2.0F;
        }
        model.body.setPos(0.0F, shoulder, -6.4F);
        model.body.setRotation(Mth.HALF_PI - tilt, 0.0F, 0.0F);
        model.body.zScale = 1.15F; // mas redonda que de pie
        model.head.setPos(0.0F, shoulder + 0.8F + stretch * 0.5F, -8.2F);
        model.head.xRot = headPitch * Mth.DEG_TO_RAD * 0.8F + 0.10F - stretch * 0.10F;
        float front = Mth.lerp(gallop, 0.75F, 1.15F) * amount, back = Mth.lerp(gallop, 0.75F, 1.05F) * amount;
        float apart = Mth.lerp(gallop, Mth.PI, 0.55F), behind = Mth.lerp(gallop, Mth.PI, 2.5F);
        leg(model.rightArm, -2.6F, shoulder + 0.4F, -5.2F, Mth.cos(beat) * front, sneaks ? 0.10F : 0.05F, FRONT * (24.0F - shoulder - 0.4F) / 8.0F);
        leg(model.leftArm, 2.6F, shoulder + 0.4F, -5.2F, Mth.cos(beat + apart) * front, sneaks ? -0.10F : -0.05F, FRONT * (24.0F - shoulder - 0.4F) / 8.0F);
        leg(model.rightLeg, -2.2F, hip + 0.4F, along - 7.2F, Mth.cos(beat + behind) * back, 0.06F, BACK * (24.0F - hip - 0.4F) / 8.4F);
        leg(model.leftLeg, 2.2F, hip + 0.4F, along - 7.2F, Mth.cos(beat + behind + apart) * back, -0.06F, BACK * (24.0F - hip - 0.4F) / 8.4F);
    }

    private static void leg(ModelPart leg, float x, float y, float z, float swing, float aside, float length) {
        leg.setPos(x, y, z);
        leg.setRotation(swing, 0.0F, aside);
        leg.yScale = length;
    }

    /** Antes de dibujarla, y con thin en false despues: el modelo es el mismo para todos los jugadores. */
    static void limbs(PlayerModel<?> model, boolean thin) {
        for (ModelPart part : new ModelPart[] {model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants}) {
            part.xScale = thin ? LIMB : 1.0F;
            part.zScale = thin ? LIMB : 1.0F;
            part.yScale = 1.0F;
        }
        model.body.zScale = 1.0F;
        model.jacket.zScale = 1.0F;
    }

    /** Las cuatro patas, al final de cada brazo y de cada pierna ya acomodados. */
    static void paws(PlayerModel<?> model, Player player, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean down = isDown(player);
        paw(model.rightArm, "mano_der", -1.0F, 10.0F, down, pose, buffers, light);
        paw(model.leftArm, "mano_izq", 1.0F, 10.0F, down, pose, buffers, light);
        paw(model.rightLeg, "pie_der", 0.0F, 11.2F, false, pose, buffers, light);
        paw(model.leftLeg, "pie_izq", 0.0F, 11.2F, false, pose, buffers, light);
    }

    /** flat: la mano apoyada en el suelo, con los dedos para adelante. */
    static void paw(ModelPart limb, String bone, float x, float y, boolean flat, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        limb.translateAndRotate(pose);
        pose.translate(x / 16.0F, y / 16.0F, 0.0F);
        pose.scale(1.0F / limb.xScale, 1.0F / limb.yScale, 1.0F / limb.zScale); // la pata no se afina ni se acorta
        if (flat) {
            pose.mulPose(Axis.XP.rotation(-Mth.HALF_PI - limb.xRot * 0.6F));
        }
        pose.scale(-1.0F, -1.0F, 1.0F); // el modelo viene con la y para arriba
        GeoPart.render(PAWS, bone, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PAWS_TEXTURE)), light);
        pose.popPose();
    }
}
