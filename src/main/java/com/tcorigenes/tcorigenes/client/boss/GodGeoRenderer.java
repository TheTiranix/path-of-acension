// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.boss;

import software.bernie.geckolib.core.animation.AnimationState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tcorigenes.tcorigenes.boss.GodBossEntity;
import com.tcorigenes.tcorigenes.client.hell.GlowLayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Dioses con modelo de Blockbench (GeckoLib): geo/god_X.geo.json, animations/god_X.animation.json, textures/entity/god/X.png, donde X es su aspecto (look). */
public class GodGeoRenderer extends GeoEntityRenderer<GodBossEntity> {
    /** Los colores del rayo, de afuera para adentro: fuego en el ojo de Deiros, luz de luna en el pecho de Luna. */
    private static final float[][] FIRE = {{0.75F, 0.02F, 0.06F, 0.45F}, {1.0F, 0.3F, 0.06F, 0.6F}, {1.0F, 0.85F, 0.55F, 0.9F}},
            MOONLIGHT = {{0.1F, 0.2F, 0.8F, 0.4F}, {0.45F, 0.65F, 1.0F, 0.6F}, {1.0F, 1.0F, 1.0F, 0.9F}};
    /** Los ojos que Nythros tiene cerrados al principio (tools/hell_models/nythros.js). */
    private static final int EYES = 34;
    /** De donde sale el rayo de Deiros: el centro de su ojo, y cuanto mas adelante. */
    private static final Vec3 IRIS = new Vec3(0.0, 10.75, 0.0);
    private static final double AHEAD = 1.6;
    /** Y el de Luna: la luna que tiene adentro. */
    private static final Vec3 MOON = new Vec3(0.0, 9.5, 0.0);
    private static final double MOON_AHEAD = 3.2;

    public GodGeoRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 0.0F;
        addRenderLayer(new GlowLayer<>(this));
    }

    private static final class Model extends GeoModel<GodBossEntity> {
        @Override
        public ResourceLocation getModelResource(GodBossEntity god) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "geo/god_" + god.look() + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(GodBossEntity god) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/entity/god/" + god.look() + skin(god) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(GodBossEntity god) {
            return ResourceLocation.fromNamespaceAndPath("tcorigenes", "animations/god_" + god.look() + ".animation.json");
        }

        @Override
        public void setCustomAnimations(GodBossEntity god, long id, AnimationState<GodBossEntity> state) {
            super.setCustomAnimations(god, id, state);
            Gaze.apply(god, getAnimationProcessor(), state.getPartialTick());
        }

        /** Deiros se va volviendo una amalgama de negro, rojo, violeta y naranja, con los ojos cada vez mas rojos; a Meidris la piel se le hace corteza. */
        private static String skin(GodBossEntity god) {
            float worn = worn(god);
            return switch (god.look()) {
                case "deiros" -> worn < 0.45F ? "" : worn < 0.95F ? "_1" : worn < 1.5F ? "_2" : "_3";
                case "meidris" -> worn < 0.35F ? "" : worn < 0.8F ? "_1" : "_2";
                default -> "";
            };
        }
    }

    /** Cuantas barras de vida lleva perdidas: 0 recien llegado, 1.5 por la mitad de la segunda. */
    private static float worn(GodBossEntity god) {
        return god.stage() + 1.0F - god.getHealth() / god.getMaxHealth();
    }

    /** Son dioses: se ven igual de iluminados de noche y en cuevas. */
    @Override
    public void render(GodBossEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, yaw, partialTick, poseStack, buffers, LightTexture.FULL_BRIGHT);
        if ("pater_final".equals(entity.look())) {
            float spread = getGeoModel().getBone("estrellas").map(bone -> bone.getScaleX()).orElse(1.0F) * getGeoModel().getBone("raiz").map(bone -> bone.getScaleX()).orElse(1.0F);
            Stars.draw(entity, poseStack, buffers, partialTick, spread);
        }
        Vec3 beam = entity.beam();
        if (!beam.equals(Vec3.ZERO)) {
            boolean moon = "luna".equals(entity.god());
            Vec3 from = (moon ? MOON : IRIS).add(Vec3.directionFromRotation(0.0F, entity.getYRot()).scale(moon ? MOON_AHEAD : AHEAD)).scale(entity.size());
            beam(poseStack, buffers, entity, from, beam, partialTick, moon ? MOONLIGHT : FIRE);
        }
    }

    /** El rayo: tres prismas de luz, uno adentro del otro, que se suman a lo que haya atras. */
    private static void beam(PoseStack pose, MultiBufferSource buffers, GodBossEntity god, Vec3 from, Vec3 to, float partialTick, float[][] colors) {
        Vec3 way = to.subtract(from);
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.atan2(way.horizontalDistance(), way.y)));
        float time = god.level().getGameTime() + partialTick, beat = 1.0F + 0.12F * (float) Math.sin(time * 1.4F), length = (float) way.length();
        VertexConsumer light = buffers.getBuffer(RenderType.lightning());
        for (int i = 0; i < colors.length; i++) {
            pose.mulPose(Axis.YP.rotationDegrees(time * (i % 2 == 0 ? 9.0F : -13.0F)));
            prism(light, pose.last().pose(), (1.1F - i * 0.4F) * god.size() * beat, length, colors[i]);
        }
        pose.popPose();
    }

    /** Un caño de seis lados, a lo largo de Y. */
    private static void prism(VertexConsumer light, Matrix4f pose, float radius, float length, float[] color) {
        for (int side = 0; side < 6; side++) {
            float a = side * Mth.PI / 3.0F, b = (side + 1) * Mth.PI / 3.0F, ax = Mth.cos(a) * radius, az = Mth.sin(a) * radius, bx = Mth.cos(b) * radius, bz = Mth.sin(b) * radius;
            light.vertex(pose, ax, 0.0F, az).color(color[0], color[1], color[2], color[3]).endVertex();
            light.vertex(pose, ax, length, az).color(color[0], color[1], color[2], color[3]).endVertex();
            light.vertex(pose, bx, length, bz).color(color[0], color[1], color[2], color[3]).endVertex();
            light.vertex(pose, bx, 0.0F, bz).color(color[0], color[1], color[2], color[3]).endVertex();
        }
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, GodBossEntity god, BakedGeoModel model, boolean isReRender, float partialTick, int light, int overlay) {
        super.scaleModelForRender(width * god.size(), height * god.size(), pose, god, model, isReRender, partialTick, light, overlay);
    }

    /** La cabeza cortada y las dos nuevas de Deiros: cada etapa muestra las suyas. */
    @Override
    public void preRender(PoseStack pose, GodBossEntity god, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer, boolean isReRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if ("deiros".equals(god.look())) {
            boolean headless = god.stage() > 0;
            show(model, "cabeza", !headless || "decapitar".equals(god.pose()));
            show(model, "munon", headless);
            show(model, "cuello_a1", headless);
            show(model, "cuello_b1", headless);
        }
        if ("nythros".equals(god.look())) {
            for (int i = 0; i < EYES; i++) {
                show(model, "ojo_" + i, god.stage() > 0);
            }
        }
        if ("meidris".equals(god.look())) { // el pelo se le va estirando en ramas
            for (int i = 1; i <= 4; i++) {
                show(model, "rama_" + i, worn(god) > 0.2F * i);
            }
        }
        super.preRender(pose, god, model, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
    }

    private static void show(BakedGeoModel model, String bone, boolean visible) {
        model.getBone(bone).ifPresent(part -> part.setHidden(!visible));
    }

    /** No se caen de costado: el que tiene una muerte propia la anima. */
    @Override
    protected float getDeathMaxRotation(GodBossEntity god) {
        return 0.0F;
    }

    @Override
    public boolean shouldShowName(GodBossEntity entity) {
        return false;
    }
}
