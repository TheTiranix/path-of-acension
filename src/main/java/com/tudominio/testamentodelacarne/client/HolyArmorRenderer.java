// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tcorigenes.tcorigenes.client.hell.GlowLayer;
import com.tudominio.testamentodelacarne.HolyArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.util.RenderUtils;

/** Dibuja la tunica holy: los panos de la falda van con las piernas, las puntas de las mangas cuelgan y el aro gira despacio. */
public class HolyArmorRenderer extends GeoArmorRenderer<HolyArmorItem> {
    private static final ResourceLocation MODEL = new ResourceLocation("testamentodelacarne", "geo/holy.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation("testamentodelacarne", "textures/models/armor/holy.png");

    public HolyArmorRenderer() {
        super(new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(HolyArmorItem item) {
                return MODEL;
            }

            @Override
            public ResourceLocation getTextureResource(HolyArmorItem item) {
                return TEXTURE;
            }

            @Override
            public ResourceLocation getAnimationResource(HolyArmorItem item) {
                return null; // no tiene animaciones de archivo
            }
        });
        addRenderLayer(new GlowLayer<>(this) {
            /** Las armaduras se dibujan un pelo mas cerca de la camara (VIEW_OFFSET_Z_LAYERING): sin el mismo corrimiento el brillo queda tapado. */
            @Override
            public void render(PoseStack pose, HolyArmorItem item, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                               float partialTick, int light, int overlay) {
                pose.pushPose();
                pose.last().pose().scaleLocal(0.99975586F);
                super.render(pose, item, model, type, buffers, buffer, partialTick, light, overlay);
                pose.popPose();
            }
        });
    }

    @Override
    protected void applyBaseTransformations(HumanoidModel<?> base) {
        super.applyBaseTransformations(base);
        // la falda cuelga del torso y cubre las piernas esten donde esten: los packs de animacion tambien las corren de lugar
        Vector3f waist = place(base.body, 0.0F, 12.0F, 0.0F);
        float straight = base.body.xRot; // agachado el torso se inclina: la falda igual cae derecha
        turn("falda_frente", straight + Math.max(0.0F, Math.max(reach(base.rightLeg, waist, -1), reach(base.leftLeg, waist, -1))));
        turn("falda_atras", straight - Math.max(0.0F, Math.max(reach(base.rightLeg, waist, 1), reach(base.leftLeg, waist, 1))));
        turn("falda_r", straight + swing(base.rightLeg, waist) * 0.6F);
        turn("falda_l", straight + swing(base.leftLeg, waist) * 0.6F);
        turn("manga_r", Mth.clamp(base.rightArm.xRot * 0.6F, -1.2F, 1.2F));
        turn("manga_l", Mth.clamp(base.leftArm.xRot * 0.6F, -1.2F, 1.2F));
        getGeoModel().getBone("aro").ifPresent(halo -> halo.setRotZ((float) (RenderUtils.getCurrentTick() * 0.012 % (Math.PI * 2))));
    }

    /** Donde queda un punto de una parte del cuerpo, contado desde su articulacion. */
    private static Vector3f place(ModelPart part, float x, float y, float z) {
        return new Vector3f(x, y, z).rotate(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot)).add(part.x, part.y, part.z);
    }

    /** Cuanto hay que abrir el pano de adelante (side -1) o el de atras (1) para que la pierna no lo atraviese. */
    private static float reach(ModelPart leg, Vector3f waist, int side) {
        float open = -1.0F;
        for (float[] point : new float[][] {{4.0F, 2.4F}, {8.0F, 2.6F}, {12.0F, 3.4F}}) {
            Vector3f at = place(leg, 0.0F, point[0], point[1] * side);
            open = Math.max(open, (float) Mth.atan2((at.z - waist.z) * side - 2.4, Math.max(1.0F, at.y - waist.y)));
        }
        return Math.min(open, 1.7F);
    }

    private static float swing(ModelPart leg, Vector3f waist) {
        Vector3f foot = place(leg, 0.0F, 12.0F, 0.0F);
        return (float) Mth.atan2(waist.z - foot.z, Math.max(1.0F, foot.y - waist.y));
    }

    private void turn(String bone, float angle) {
        getGeoModel().getBone(bone).ifPresent(b -> b.setRotX(angle));
    }
}
