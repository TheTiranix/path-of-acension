// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import net.minecraft.client.renderer.LightTexture;
import java.util.function.ToDoubleFunction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.progression.SkillTree;
import com.tcorigenes.tcorigenes.progression.client.ClientSkillData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Geometria extra segun la raza del jugador (ver ClientRaceData, sincronizada por
 * RaceSyncPacket): cuernos de Demonio, antenas del Siervo, alas de Angel y deformidad del
 * Malnacido. La altura del Ender Warrior se maneja aparte via RenderPlayerEvent.Pre/Post
 * (ver RaceRenderEvents).
 */
public class RaceFeaturesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation HORNS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/demon_horns.png");
    private static final ResourceLocation ANTENNAS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/siervo_antennas.png");
    private static final ResourceLocation WINGS_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/angel_wings.png");
    private static final ResourceLocation WINGS_GOLD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/angel_wings_gold.png");
    /** tools/hell_models/automata.js */
    private static final ResourceLocation GEARS = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "geo/automata_engranajes.geo.json");
    private static final ResourceLocation GEARS_TEXTURE = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/automata_engranajes.png");
    private static final ResourceLocation GEARS_NEON = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/automata_engranajes_glowmask.png");

    private static final ResourceLocation CRUCIFIX_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/crucifix.png");
    private static final ResourceLocation TAIL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/demon_tail.png");
    private static final ResourceLocation HALO_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/angel_halo.png");
    private static final ResourceLocation EYES_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/siervo_eyes.png");

    private static final ResourceLocation RAT_TEXTURE = ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "textures/entity/race/rat.png");

    private final ModelPart rat;
    private final ModelPart ratSkin;
    private final ModelPart crucifix;
    private final ModelPart tail;
    private final ModelPart halo;
    private final ModelPart eyes;
    private final ModelPart horns;
    private final ModelPart wings;
    private final ModelPart antennas;

    public RaceFeaturesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet modelSet) {
        super(parent);
        this.rat = modelSet.bakeLayer(ModModelLayers.RAT);
        this.ratSkin = modelSet.bakeLayer(ModModelLayers.RAT_SKIN);
        this.crucifix = modelSet.bakeLayer(ModModelLayers.CRUCIFIX);
        this.tail = modelSet.bakeLayer(ModModelLayers.DEMON_TAIL);
        this.halo = modelSet.bakeLayer(ModModelLayers.ANGEL_HALO);
        this.eyes = modelSet.bakeLayer(ModModelLayers.SIERVO_EYES);
        this.horns = modelSet.bakeLayer(ModModelLayers.DEMON_HORNS);
        this.wings = modelSet.bakeLayer(ModModelLayers.ANGEL_WINGS);
        this.antennas = modelSet.bakeLayer(ModModelLayers.SIERVO_ANTENNAS);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                        float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        Race race = ClientRaceData.get(player.getUUID());
        if (race == Race.DEMONIO) {
            poseStack.pushPose();
            this.getParentModel().head.translateAndRotate(poseStack);
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutout(HORNS_TEXTURE));
            horns.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            renderTail(poseStack, buffer, packedLight, ageInTicks, limbSwingAmount);
        } else if (race == Race.SIERVO_DE_LA_LUNA) {
            poseStack.pushPose();
            this.getParentModel().head.translateAndRotate(poseStack);
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutout(ANTENNAS_TEXTURE));
            antennas.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            renderEyes(poseStack, buffer, player, ageInTicks);
        } else if (race == Race.ANGEL) {
            poseStack.pushPose();
            this.getParentModel().body.translateAndRotate(poseStack);
            poseWings(WingAnimation.openness(player, partialTick), ageInTicks);
            // Translucent (no cutout): la textura tiene un degrade real de transparencia en las
            // puntas para que no se vea como un bloque duro.
            // Con el arbol de habilidades al maximo las alas se vuelven doradas (solo se sabe el arbol del jugador local).
            boolean gold = player == Minecraft.getInstance().player && treeMaxed();
            VertexConsumer consumer = buffer.getBuffer(gold ? RenderType.entityTranslucentEmissive(WINGS_GOLD_TEXTURE) : RenderType.entityTranslucent(WINGS_TEXTURE));
            wings.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            renderHalo(poseStack, buffer, ageInTicks);
        } else if (race == Race.RATA) {
            renderRat(poseStack, buffer, packedLight, player, limbSwingAmount, ageInTicks);
        } else if (race == Race.DEVOTO) {
            renderCrucifix(poseStack, buffer, packedLight, player, limbSwing, limbSwingAmount, ageInTicks);
        } else if (race == Race.MALNACIDO && !ClientRaceData.isPurified(player.getUUID())) {
            renderMalnacido(poseStack, buffer, packedLight, player);
        } else if (race == Race.AUTOMATA) {
            renderGears(poseStack, buffer, packedLight, player, ageInTicks);
        }
    }

    /** Hocico y orejas con la piel del jugador, bigotes que tiemblan y una cola que arrastra. */
    private void renderRat(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwingAmount, float ageInTicks) {
        ModelPart face = this.rat.getChild("head"), segment = this.rat;
        float sniff = (float) Math.max(0.0, Math.sin(ageInTicks * 0.09F)) * (float) Math.sin(ageInTicks * 1.3F) * 0.12F;
        face.getChild("left_whiskers").zRot = sniff;
        face.getChild("right_whiskers").zRot = -sniff;
        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        this.ratSkin.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(player.getSkinTextureLocation())), packedLight, OverlayTexture.NO_OVERLAY);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(RAT_TEXTURE));
        face.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        float sway = 0.16F + Math.min(1.0F, limbSwingAmount) * 0.22F;
        boolean down = RatPose.isDown(player);
        for (int i = 0; i < ModModelLayers.RAT_TAIL; i++) {
            segment = segment.getChild("tail_" + i);
            segment.yRot = (float) Math.sin(ageInTicks * 0.11F - i * 0.7F) * sway;
            segment.xRot = down ? (i == 0 ? -1.35F : i < 3 ? 0.02F : 0.10F) : i == 0 ? -0.75F : i < 3 ? 0.20F : 0.30F; // en cuatro patas sigue la linea del lomo
        }
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        this.rat.getChild("tail_0").render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(RAT_TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        RatPose.paws(this.getParentModel(), player, poseStack, buffer, packedLight);
    }

    /** Cuanto hay que adelantar lo que cuelga del pecho para que quede por encima de la pechera: las de modelo propio son mas gruesas que las comunes. */
    private float overArmor(AbstractClientPlayer player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.isEmpty() || !(chest.getItem() instanceof ArmorItem)) {
            return 0.0F;
        }
        HumanoidModel<?> worn = IClientItemExtensions.of(chest).getHumanoidArmorModel(player, chest, EquipmentSlot.CHEST, this.getParentModel());
        return worn == this.getParentModel() ? 0.7F : 2.0F;
    }

    /** Crucifijo dorado que cuelga del cuello y se mece un poco al caminar. */
    private void renderCrucifix(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks) {
        ModelPart cross = this.crucifix.getChild("cross");
        cross.xRot = Math.min(0.5F, limbSwingAmount * 0.6F) * (float) Math.sin(limbSwing * 0.6662F) * 0.5F + (float) Math.sin(ageInTicks * 0.05F) * 0.03F;
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.0F, -overArmor(player) / 16.0F);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(CRUCIFIX_TEXTURE));
        this.crucifix.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /** Cola de demonio: la onda recorre los segmentos de la base a la punta y se mueve siempre, aunque este quieto. */
    private void renderTail(PoseStack poseStack, MultiBufferSource buffer, int packedLight, float ageInTicks, float limbSwingAmount) {
        float amplitude = 0.32F + Math.min(1.0F, limbSwingAmount) * 0.25F;
        ModelPart segment = this.tail;
        for (int i = 0; i < ModModelLayers.TAIL_SEGMENTS; i++) {
            segment = segment.getChild("tail_" + i);
            segment.yRot = (float) Math.sin(ageInTicks * 0.13F - i * 0.65F) * amplitude;
            segment.xRot = (i == 0 ? 0.55F : 0.12F) + (float) Math.sin(ageInTicks * 0.09F - i * 0.5F) * 0.07F;
        }
        ModelPart heart = segment.getChild("heart");
        heart.zRot = (float) Math.sin(ageInTicks * 0.13F - ModModelLayers.TAIL_SEGMENTS * 0.65F) * 0.35F;
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TAIL_TEXTURE));
        this.tail.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /** Aureola dorada sobre la cabeza: gira despacio, sube y baja apenas y brilla. */
    private void renderHalo(PoseStack poseStack, MultiBufferSource buffer, float ageInTicks) {
        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        poseStack.translate(0.0F, (float) Math.sin(ageInTicks * 0.08F) * 0.015F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(ageInTicks * 1.5F));
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_TEXTURE));
        this.halo.render(poseStack, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    /** Los ojos del Siervo de la Luna brillan de noche (con un pulso suave). */
    private void renderEyes(PoseStack poseStack, MultiBufferSource buffer, AbstractClientPlayer player, float ageInTicks) {
        long time = player.level().getDayTime() % 24000L;
        if (time < 12600L || time > 23400L) {
            return;
        }
        float pulse = 0.75F + 0.25F * (float) Math.sin(ageInTicks * 0.1F);
        poseStack.pushPose();
        this.getParentModel().head.translateAndRotate(poseStack);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(EYES_TEXTURE));
        this.eyes.render(poseStack, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, pulse, pulse, pulse, 1.0F);
        poseStack.popPose();
    }

    /** true si el jugador ya desbloqueo TODOS los nodos del arbol de su clase actual. */
    private static boolean treeMaxed() {
        var cls = ClientSkillData.playerClass();
        var nodes = SkillTree.forClass(cls);
        if (nodes.isEmpty()) {
            return false;
        }
        var unlocked = ClientSkillData.unlocked();
        return nodes.stream().allMatch(node -> unlocked.contains(node.storageKey()));
    }

    /** Los engranajes de acero negro y el nucleo del pecho, con el neon prendido. Los de la espalda engranan: el chico gira al reves y mas rapido. */
    private void renderGears(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float ageInTicks) {
        float spin = ageInTicks * 0.08F;
        ToDoubleFunction<String> turns = bone -> switch (bone) {
            case "hombro_der", "hombro_izq" -> spin;
            case "espalda" -> spin * 0.6F;
            case "espalda_chica" -> -spin * 0.9F;
            default -> 0.0F;
        };
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);
        poseStack.scale(-1.0F, -1.0F, 1.0F); // el modelo viene con la y para arriba
        GeoPart.render(GEARS, poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(GEARS_TEXTURE)), packedLight, turns);
        GeoPart.render(GEARS, poseStack, buffer.getBuffer(RenderType.entityTranslucentEmissive(GEARS_NEON)), LightTexture.FULL_BRIGHT, turns);
        poseStack.popPose();
    }

    /**
     * Alas plegadas contra la espalda (open = 0) que se abren en abanico al planear o volar (open = 1); abiertas
     * aletean apenas.
     */
    private void poseWings(float open, float ageInTicks) {
        float eased = open * open * (3.0F - 2.0F * open);
        float flap = eased * (float) Math.sin(ageInTicks * 0.2F) * 0.06F;
        for (int i = 0; i < ModModelLayers.FEATHERS_PER_WING; i++) {
            float fan = ModModelLayers.featherFan(i) * eased + (0.04F + i * 0.02F) * (1.0F - eased);
            float droop = ModModelLayers.featherDroop(i) + 0.18F * (1.0F - eased);
            for (int side = 0; side < 2; side++) {
                float sign = side == 0 ? 1.0F : -1.0F;
                ModelPart feather = this.wings.getChild((side == 0 ? "left_feather_" : "right_feather_") + i);
                feather.xRot = droop;
                feather.yRot = sign * fan;
                feather.zRot = sign * flap;
            }
        }
    }

    /**
     * Deformidad del Malnacido, dibujada como CAPA (igual que cuernos/alas, que sabemos que se ven):
     * cabeza y brazo derecho agrandados, mas un tinte enfermizo sobre toda la piel. Antes se escalaban
     * las partes del modelo en RenderPlayerEvent.Pre, pero otros mods (animaciones, Better Combat)
     * pisan la pose despues de eso y la deformidad no se veia. Aca se aplica ya con el modelo posado,
     * y el cuerpo original queda tapado por la copia mas grande.
     */
    private void renderMalnacido(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player) {
        PlayerModel<AbstractClientPlayer> model = this.getParentModel();
        ResourceLocation skin = player.getSkinTextureLocation();

        RaceRenderEvents.setMalnacidoScale(model, true);
        VertexConsumer solid = buffer.getBuffer(RenderType.entityCutoutNoCull(skin));
        model.head.render(poseStack, solid, packedLight, OverlayTexture.NO_OVERLAY);
        model.hat.render(poseStack, solid, packedLight, OverlayTexture.NO_OVERLAY);
        model.rightArm.render(poseStack, solid, packedLight, OverlayTexture.NO_OVERLAY);
        model.rightSleeve.render(poseStack, solid, packedLight, OverlayTexture.NO_OVERLAY);

        // Tinte verdoso enfermizo sobre toda la piel.
        VertexConsumer tint = buffer.getBuffer(RenderType.entityTranslucent(skin));
        model.renderToBuffer(poseStack, tint, packedLight, OverlayTexture.NO_OVERLAY, 0.45F, 0.85F, 0.4F, 0.5F);
        RaceRenderEvents.setMalnacidoScale(model, false);
    }
}
