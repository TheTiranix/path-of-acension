// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.core.WeakPointAnchor;
import com.tcorigenes.tcorigenes.core.WeakPointEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Dibuja el punto debil como la carga ignea de vanilla (mismo sprite), pero extremadamente
 * roja, con 10% de translucidez, mas grande que una bola de fuego comun y a maximo brillo.
 * Solo se dibuja para el jugador dueño del marcador.
 */
public class WeakPointRenderer extends EntityRenderer<WeakPointEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/weak_point.png");
    /** Radio "normal" (por hitbox) al que corresponde el tamaño visual de siempre; el resto escala desde aca. */
    private static final float DEFAULT_RADIUS = 0.5F;
    private static final float DEFAULT_SIZE = 0.9F;
    private static final int FULL_BRIGHT = 15728880;

    public WeakPointRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WeakPointEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.getUUID().equals(entity.getOwnerId())) {
            return;
        }
        poseStack.pushPose();
        // Sobre el MODELO del mob (arriba/adelante segun la marca), no sobre su hitbox; si no se puede leer,
        // queda la posicion por hitbox con el tamaño de siempre.
        float size = DEFAULT_SIZE;
        if (entity.level().getEntity(entity.getTargetId()) instanceof LivingEntity target) {
            WeakPointModelAnchor.Result result = WeakPointModelAnchor.compute(target, entity.getPosition(partialTick),
                    partialTick, this.entityRenderDispatcher, entity.isPriorityHeight());
            if (result != null) {
                poseStack.translate(result.offset().x, result.offset().y, result.offset().z);
                size = DEFAULT_SIZE * (float) (result.radius() / DEFAULT_RADIUS);
            } else { // sobre el cuerpo como se lo ve en este cuadro: el marcador va por su cuenta y se quedaba atras
                Vec3 at = WeakPointAnchor.of(target, entity.isPriorityHeight(), target.getPosition(partialTick), Mth.rotLerp(partialTick, target.yBodyRotO, target.yBodyRot));
                Vec3 own = entity.getPosition(partialTick);
                poseStack.translate(at.x - own.x, at.y - own.y, at.z - own.z);
            }
        }
        poseStack.scale(size, size, size);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        vertex(consumer, pose.pose(), pose.normal(), 0, 0, 0, 1);
        vertex(consumer, pose.pose(), pose.normal(), 1, 0, 1, 1);
        vertex(consumer, pose.pose(), pose.normal(), 1, 1, 1, 0);
        vertex(consumer, pose.pose(), pose.normal(), 0, 1, 0, 0);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, int x, int y, int u, int v) {
        // Rojo puro, alfa 230/255 (~10% translucido).
        consumer.vertex(pose, x - 0.5F, y - 0.25F, 0.0F)
                .color(255, 255, 255, 255)
                .uv((float) u, (float) v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(WeakPointEntity entity) {
        return TEXTURE;
    }
}
