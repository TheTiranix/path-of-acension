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
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Los efectos sobre la imagen ya dibujada: copia lo que hay en pantalla y la vuelve a pintar entera con un shader que lee esa copia (Sampler0, y la profundidad en Sampler1). */
final class ScreenPass {
    private static RenderTarget before;

    private ScreenPass() {
    }

    /**
     * Se registran todos aca. Forge distingue a los que escuchan un evento por paquete, nombre corto de la clase y metodo: con un Register adentro de cada efecto llamaba
     * tantas veces al primero y los otros no cargaban nunca.
     */
    @EventBusSubscriber(modid = "tcorigenes", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Register {
        @SubscribeEvent
        public static void onShaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(load(event, "sun_burn"), shader -> SunGlare.shader = shader);
            event.registerShader(load(event, "heat_haze"), shader -> HeatHaze.shader = shader);
            event.registerShader(load(event, "drowsy"), shader -> Drowsy.shader = shader);
            event.registerShader(load(event, "madness"), shader -> Mad.shader = shader);
        }

        private static ShaderInstance load(RegisterShadersEvent event, String name) throws IOException {
            return new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath("tcorigenes", name), DefaultVertexFormat.POSITION_TEX);
        }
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
