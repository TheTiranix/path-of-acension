// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;

/** Los efectos sobre la imagen ya dibujada: copia lo que hay en pantalla y la vuelve a pintar entera con un shader que lee esa copia (Sampler0, y la profundidad en Sampler1). */
final class ScreenPass {
    private static RenderTarget before;

    private ScreenPass() {
    }

    static void draw(ShaderInstance shader, boolean depth) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (before == null) {
            before = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            before.setFilterMode(GlConst.GL_LINEAR);
        } else if (before.width != main.width || before.height != main.height) {
            before.resize(main.width, main.height, Minecraft.ON_OSX);
            before.setFilterMode(GlConst.GL_LINEAR);
        }
        if (depth) {
            before.copyDepthFrom(main);
        }
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, before.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        main.bindWrite(true);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, before.getColorTextureId());
        RenderSystem.setShaderTexture(1, before.getDepthTextureId());
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(-1.0, -1.0, 0.0).uv(0.0F, 0.0F).endVertex();
        buffer.vertex(1.0, -1.0, 0.0).uv(1.0F, 0.0F).endVertex();
        buffer.vertex(1.0, 1.0, 0.0).uv(1.0F, 1.0F).endVertex();
        buffer.vertex(-1.0, 1.0, 0.0).uv(0.0F, 1.0F).endVertex();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
