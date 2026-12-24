// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Lo que se mueve en el cielo de Heaven: estrellas que titilan cada una a su ritmo, galaxias y cumulos que giran, y estrellas fugaces. Todo suma luz. */
final class HeavenLights {
    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/environment/heaven_lights.png");
    /** Medidas de la lamina (LIGHTS en gen_heaven_sky.py): 4 x 3 dibujos de 64, y en la fila de abajo las estrellas, de 16, y la fugaz. */
    private static final float WIDE = 256.0F;
    private static final float HIGH = 192.0F;
    private static final int STARS = 1500;
    private static final int[] TINTS = {0xFFFFFF, 0xFFFFFF, 0xC4DCFF, 0x9EC4FF, 0xFFE2B8, 0xFFB98C, 0xE4C4FF};
    /** Todo el cielo da una vuelta en media hora, alrededor de este eje. */
    private static final Vector3f POLE = new Vector3f(0.42F, 0.86F, -0.28F).normalize();
    private static final float TURN = Mth.TWO_PI / 36000.0F;
    /** Ticks entre una fugaz y la siguiente. */
    private static final float BEAT = 110.0F;

    private record Star(Vector3f at, float size, int sprite, int tint, float speed, float phase) {
    }

    /** tilt: cuanto se la ve de costado. */
    private record Body(Vector3f at, float size, int cell, float tilt, float lean, float spin) {
    }

    private final Star[] stars = new Star[STARS];
    private final Body[] bodies;
    private final Vector3f at = new Vector3f();
    private final Vector3f right = new Vector3f();
    private final Vector3f up = new Vector3f();

    HeavenLights() {
        RandomSource random = RandomSource.create(7731L);
        for (int i = 0; i < STARS; i++) {
            float roll = random.nextFloat();
            int sprite = roll < 0.72F ? 0 : roll < 0.94F ? 1 : 2;
            float size = sprite == 0 ? 1.5F + 1.3F * random.nextFloat() : sprite == 1 ? 2.0F + 1.6F * random.nextFloat() : 3.4F + 3.4F * random.nextFloat();
            stars[i] = new Star(anywhere(random, -0.45F), size, sprite, TINTS[random.nextInt(TINTS.length)], 0.03F + 0.11F * random.nextFloat(), random.nextFloat() * Mth.TWO_PI);
        }
        // las grandes, puestas a mano para que siempre haya alguna a la vista; las chicas, por cualquier lado
        Body[] big = {new Body(point(38.0F, 44.0F), 15.0F, 0, 0.62F, 0.5F, 0.0011F), new Body(point(158.0F, 36.0F), 13.0F, 1, 0.45F, -0.7F, -0.0013F),
                new Body(point(262.0F, 50.0F), 14.0F, 2, 0.70F, 1.1F, 0.0010F), new Body(point(105.0F, 62.0F), 9.0F, 3, 0.30F, 0.2F, 0.0008F),
                new Body(point(210.0F, 22.0F), 9.0F, 4, 0.0F, 0.0F, 0.0003F), new Body(point(312.0F, 30.0F), 12.0F, 5, 0.0F, 0.4F, 0.0002F),
                new Body(point(70.0F, 20.0F), 10.0F, 6, 0.0F, 1.9F, -0.0003F), new Body(point(340.0F, 68.0F), 11.0F, 6, 0.2F, 0.7F, 0.0003F)};
        bodies = new Body[big.length + 22];
        System.arraycopy(big, 0, bodies, 0, big.length);
        for (int i = big.length; i < bodies.length; i++) {
            bodies[i] = new Body(anywhere(random, -0.1F), 2.4F + 3.2F * random.nextFloat(), random.nextInt(5), 0.8F * random.nextFloat(), random.nextFloat() * Mth.TWO_PI,
                    0.0016F * (random.nextBoolean() ? 1 : -1));
        }
    }

    /** Un lugar cualquiera del cielo, no mas abajo que eso. */
    private static Vector3f anywhere(RandomSource random, float lowest) {
        float y = lowest + (1.0F - lowest) * random.nextFloat();
        float around = random.nextFloat() * Mth.TWO_PI;
        float flat = Mth.sqrt(1.0F - y * y);
        return new Vector3f(flat * Mth.cos(around), y, flat * Mth.sin(around));
    }

    /** En grados: para donde y a que altura. */
    private static Vector3f point(float around, float height) {
        float a = around * Mth.DEG_TO_RAD;
        float h = height * Mth.DEG_TO_RAD;
        return new Vector3f(Mth.cos(h) * Mth.cos(a), Mth.sin(h), Mth.cos(h) * Mth.sin(a));
    }

    void draw(PoseStack pose, float time) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SHEET);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Matrix4f matrix = pose.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Quaternionf sky = new Quaternionf().rotationAxis(time * TURN % Mth.TWO_PI, POLE);
        for (Body body : bodies) {
            float alpha = place(sky, body.at);
            if (alpha > 0.0F) {
                // gira en su propio plano, que esta inclinado
                axes(body.lean);
                up.mul(Mth.cos(body.tilt * Mth.HALF_PI)).add(at.x * Mth.sin(body.tilt * Mth.HALF_PI), at.y * Mth.sin(body.tilt * Mth.HALF_PI), at.z * Mth.sin(body.tilt * Mth.HALF_PI));
                float turn = time * body.spin % Mth.TWO_PI;
                float cos = Mth.cos(turn);
                float sin = Mth.sin(turn);
                Vector3f across = new Vector3f(right).mul(cos).add(up.x * sin, up.y * sin, up.z * sin);
                up.mul(cos).sub(right.x * sin, right.y * sin, right.z * sin);
                right.set(across);
                quad(buffer, matrix, body.size, body.size, body.cell % 4 * 64, body.cell / 4 * 64, 64, 64, 0xFFFFFF, alpha);
            }
        }
        for (Star star : stars) {
            float alpha = place(sky, star.at);
            if (alpha <= 0.0F) {
                continue;
            }
            // dos ondas: la mayor parte del tiempo brilla parejo y cada tanto parpadea
            float wave = 0.5F + 0.5F * Mth.sin(time * star.speed + star.phase);
            float blink = 0.5F + 0.5F * Mth.sin(time * star.speed * 2.7F + star.phase * 3.0F);
            float light = 1.0F - 0.75F * wave * wave * blink;
            axes(0.0F);
            float size = star.size * (0.80F + 0.20F * light);
            quad(buffer, matrix, size, size, star.sprite * 16, 128, 15, 15, star.tint, alpha * light);
        }
        shooting(buffer, matrix, time);
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.defaultBlendFunc();
    }

    /** Pone at donde esta ahora eso, y devuelve cuanto se ve: nada por debajo del horizonte, que es donde estan las islas de abajo. */
    private float place(Quaternionf sky, Vector3f where) {
        sky.transform(where, at);
        return Mth.clamp((at.y + 0.16F) * 6.0F, 0.0F, 1.0F);
    }

    /** right y up, tangentes al cielo en at. */
    private void axes(float lean) {
        if (Math.abs(at.y) > 0.99F) {
            right.set(1.0F, 0.0F, 0.0F);
        } else {
            right.set(-at.z, 0.0F, at.x).normalize();
        }
        up.set(right).cross(at);
        if (lean != 0.0F) {
            Quaternionf turn = new Quaternionf().rotationAxis(lean, at);
            turn.transform(right);
            turn.transform(up);
        }
    }

    /** Un dibujo de la lamina en at, a lo largo de right y up. */
    private void quad(BufferBuilder buffer, Matrix4f matrix, float width, float height, float u, float v, float w, float h, int tint, float alpha) {
        int a = (int) (alpha * 255.0F);
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -1.0F : 1.0F;
            float y = i < 2 ? -1.0F : 1.0F;
            buffer.vertex(matrix, at.x * 98.0F + right.x * x * width + up.x * y * height, at.y * 98.0F + right.y * x * width + up.y * y * height,
                            at.z * 98.0F + right.z * x * width + up.z * y * height)
                    .uv((u + (x > 0 ? w : 0)) / WIDE, (v + (y > 0 ? h : 0)) / HIGH).color(tint >> 16 & 255, tint >> 8 & 255, tint & 255, a).endVertex();
        }
    }

    /** Una fugaz cada tanto, y a veces otra enseguida: cruza un pedazo de cielo en menos de un segundo. */
    private void shooting(BufferBuilder buffer, Matrix4f matrix, float time) {
        for (int i = 0; i < 2; i++) {
            float shifted = time + i * BEAT * 0.37F;
            int beat = Mth.floor(shifted / BEAT);
            RandomSource random = RandomSource.create(beat * 341873128712L + i);
            random.nextInt();
            float since = (shifted - beat * BEAT - random.nextInt(60)) / (12.0F + random.nextInt(9));
            if (since <= 0.0F || since >= 1.0F || i == 1 && random.nextInt(3) != 0) {
                continue;
            }
            Vector3f from = anywhere(random, 0.35F);
            Vector3f way = new Vector3f(anywhere(random, -0.4F)).cross(from).normalize();
            float arc = 0.55F * since;
            at.set(from).mul(Mth.cos(arc)).add(way.x * Mth.sin(arc), way.y * Mth.sin(arc), way.z * Mth.sin(arc));
            right.set(way).mul(Mth.cos(arc)).sub(from.x * Mth.sin(arc), from.y * Mth.sin(arc), from.z * Mth.sin(arc));
            up.set(right).cross(at);
            quad(buffer, matrix, 11.0F, 0.95F, 0, 160, 64, 5, 0xFFFFFF, Mth.sin(since * Mth.PI));
        }
    }
}
