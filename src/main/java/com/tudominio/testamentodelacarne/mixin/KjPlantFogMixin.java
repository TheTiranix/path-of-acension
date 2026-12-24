// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Flores y cultivos del color del cielo con KJ Foliage: pone el lugar de cada columna en ModelViewMat, y la niebla de vanilla (cilindrica) mide desde ahi con
 * y = 0, o sea que cuenta la altura de la camara como distancia. Aca va donde lo pone vanilla, en ChunkOffset; la posicion final es la misma.
 */
@Pseudo
@Mixin(targets = "com.khaojee05.kjgrass.PlantManager", remap = false)
public abstract class KjPlantFogMixin {
    @Unique
    private Matrix4f testamentodelacarne$view;
    @Unique
    private float[] testamentodelacarne$offset;

    @Redirect(method = "render", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;translate(FFF)Lorg/joml/Matrix4f;"))
    private Matrix4f testamentodelacarne$remember(Matrix4f view, float x, float y, float z) {
        testamentodelacarne$offset = new float[] {x, y, z};
        return testamentodelacarne$view = view.translate(x, y, z);
    }

    /** Solo se llama si el sombreado tiene ChunkOffset, y ya con ModelViewMat puesto. */
    @Redirect(method = "render", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/shaders/Uniform;m_5889_(FFF)V"))
    private void testamentodelacarne$moveToOffset(Uniform chunkOffset, float x, float y, float z) {
        ShaderInstance shader = RenderSystem.getShader();
        float[] at = testamentodelacarne$offset;
        if (shader == null || shader.MODEL_VIEW_MATRIX == null || at == null) {
            chunkOffset.set(x, y, z);
            return;
        }
        shader.MODEL_VIEW_MATRIX.set(testamentodelacarne$view.translate(-at[0], -at[1], -at[2]));
        chunkOffset.set(at[0], at[1], at[2]);
    }
}
