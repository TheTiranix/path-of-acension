// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

/** Dibuja un modelo de Blockbench (geo) suelto, sin entidad: lo que un jugador lleva encima. Los ejes son los de Blockbench: y para arriba, el norte es el frente. */
public final class GeoPart {
    private GeoPart() {
    }

    /** spin: cuanto gira cada hueso sobre z, en radianes. */
    public static void render(ResourceLocation model, PoseStack pose, VertexConsumer buffer, int light, ToDoubleFunction<String> spin) {
        BakedGeoModel baked = GeckoLibCache.getBakedModels().get(model);
        if (baked != null) {
            for (GeoBone bone : baked.topLevelBones()) {
                bone(bone, pose, buffer, light, spin);
            }
        }
    }

    /** Un solo hueso de los de afuera, quieto: para un modelo que trae varias piezas sueltas. */
    public static void render(ResourceLocation model, String name, PoseStack pose, VertexConsumer buffer, int light) {
        BakedGeoModel baked = GeckoLibCache.getBakedModels().get(model);
        if (baked != null) {
            for (GeoBone bone : baked.topLevelBones()) {
                if (bone.getName().equals(name)) {
                    bone(bone, pose, buffer, light, n -> 0.0);
                }
            }
        }
    }

    private static void bone(GeoBone bone, PoseStack pose, VertexConsumer buffer, int light, ToDoubleFunction<String> spin) {
        pose.pushPose();
        bone.setRotZ((float) spin.applyAsDouble(bone.getName()));
        RenderUtils.prepMatrixForBone(pose, bone);
        for (GeoCube cube : bone.getCubes()) {
            pose.pushPose();
            RenderUtils.translateToPivotPoint(pose, cube);
            RenderUtils.rotateMatrixAroundCube(pose, cube);
            RenderUtils.translateAwayFromPivotPoint(pose, cube);
            Matrix3f normals = pose.last().normal();
            Matrix4f points = pose.last().pose();
            for (GeoQuad quad : cube.quads()) {
                if (quad == null) {
                    continue;
                }
                Vector3f normal = normals.transform(new Vector3f(quad.normal()));
                for (GeoVertex vertex : quad.vertices()) {
                    Vector3f at = points.transformPosition(new Vector3f(vertex.position()));
                    buffer.vertex(at.x(), at.y(), at.z(), 1.0F, 1.0F, 1.0F, 1.0F, vertex.texU(), vertex.texV(), OverlayTexture.NO_OVERLAY, light, normal.x(), normal.y(), normal.z());
                }
            }
            pose.popPose();
        }
        for (GeoBone child : bone.getChildBones()) {
            bone(child, pose, buffer, light, spin);
        }
        pose.popPose();
    }
}
