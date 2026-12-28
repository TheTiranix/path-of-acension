// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Los carteles de daño: el simbolo del elemento y el numero en la letra del menu (tools/gen_damage_font.py), que saltan del golpe, se frenan en el aire y se apagan. Se calcula donde cae cada
 * uno en la pantalla y se dibujan todos juntos, de una sola vez y debajo de la interfaz: asi se ven igual con cualquier shaderpack. Los golpes seguidos del mismo tipo se suman en el mismo cartel.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class DamagePops {
    /** Color de arriba y de abajo. El orden es el de la hoja y el de ElementalDamageIndicator.KINDS. */
    private enum Kind {
        FIRE(0xFFD98A, 0xE2371C), ICE(0xF4FDFF, 0x58C4EE), WATER(0xB4DAFF, 0x2470E4), LIGHT(0xFFFCE4, 0xF2BE2C), ENDER(0xE9B2FF, 0x7F22C0), LUNAR(0xEFEBFF, 0x9686FF),
        EARTH(0xF3D6A2, 0xA5662C), AIR(0xFFFFFF, 0xAEC2C8), ELECTRIC(0xE0FFFF, 0x1FB4C6), NATURAL(0xDDF7A0, 0x4C9C28), OTHER(0xFFF8EA, 0xBCA68C), CRITICAL(0xFFD2C0, 0xB0101C);

        final int top;
        final int bottom;

        Kind(int top, int bottom) {
            this.top = top;
            this.bottom = bottom;
        }
    }

    private static final class Pop {
        final int entity;
        final Kind kind;
        final boolean critical;
        Vec3 at;
        /** Para que lado salta, de -1 a 1. */
        final float side;
        float total;
        String text;
        int age;
        /** Ticks desde el ultimo golpe que se le sumo. */
        int since;

        Pop(int entity, Kind kind, boolean critical, Vec3 at, float side) {
            this.entity = entity;
            this.kind = kind;
            this.critical = critical;
            this.at = at;
            this.side = side;
        }

        int lasts() {
            return critical ? 32 : 24;
        }
    }

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath("tcorigenes", "textures/gui/damage.png");
    private static final float SHEET_W = 512.0F, SHEET_H = 128.0F;
    private static final String GLYPHS = "0123456789.k";
    private static final float[] WIDE = {27.4F, 17.1F, 25.9F, 23.9F, 25.5F, 23.5F, 26.6F, 22.8F, 25.2F, 26.6F, 10.6F, 27.8F};
    private static final int CELL_W = 40, CELL_H = 48, ICON = 42;
    /** Donde empieza la cifra adentro de su celda. */
    private static final float BEARING = 4.0F;
    private static final int MOST = 48, MERGE = 10, FADE = 9;
    private static final double FAR = 40.0;
    /** Alto de una celda en la pantalla, en pixeles de la interfaz, a unos diez bloques. */
    private static final float SIZE = 22.0F, SIZE_CRITICAL = 30.0F;

    private static final List<Pop> POPS = new ArrayList<>();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 eye = Vec3.ZERO;
    private static float partial;
    private static int count;

    private DamagePops() {
    }

    public static void add(int id, int kind, float amount, boolean critical) {
        Minecraft mc = Minecraft.getInstance();
        Entity body = mc.level == null ? null : mc.level.getEntity(id);
        if (body == null || mc.player == null || kind < 0 || kind >= Kind.values().length || body.distanceToSqr(mc.player) > FAR * FAR) {
            return;
        }
        Vec3 at = new Vec3(body.getX(), body.getY(0.95), body.getZ());
        for (Pop pop : POPS) {
            if (pop.entity == id && pop.kind.ordinal() == kind && pop.critical == critical && pop.since <= MERGE) {
                pop.total += amount;
                pop.text = write(pop.total);
                pop.at = at;
                pop.age = Math.min(pop.age, 6);
                pop.since = 0;
                return;
            }
        }
        Vec3 from = mc.gameRenderer.getMainCamera().getPosition();
        if (body != mc.player && mc.level.clip(new ClipContext(from, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) {
            return; // del otro lado de una pared
        }
        if (POPS.size() >= MOST) {
            POPS.remove(0);
        }
        count++;
        Pop pop = new Pop(id, Kind.values()[kind], critical, at, (count % 2 == 0 ? 1.0F : -1.0F) * (0.45F + 0.55F * (count * 0.618F % 1.0F)));
        pop.total = amount;
        pop.text = write(amount);
        POPS.add(pop);
    }

    private static String write(float amount) {
        String text = amount >= 1000.0F ? String.format(Locale.ROOT, "%.1fk", amount / 1000.0F) : String.format(Locale.ROOT, amount < 10.0F ? "%.1f" : "%.0f", amount);
        return text.replace(".0", "");
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || POPS.isEmpty() || Minecraft.getInstance().isPaused()) {
            return;
        }
        if (Minecraft.getInstance().level == null) {
            POPS.clear();
            return;
        }
        POPS.removeIf(pop -> {
            pop.since++;
            return ++pop.age >= pop.lasts();
        });
    }

    /** Desde donde se mira en este cuadro. No en AFTER_LEVEL: ahi Forge no pasa el giro de la camara, y el numero solo caia en su lugar mirando al sur. */
    @SubscribeEvent
    public static void onLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !POPS.isEmpty()) {
            VIEW.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
            eye = event.getCamera().getPosition();
            partial = event.getPartialTick();
        }
    }

    /** Con la viñeta y no en RenderGuiEvent: Gnetum guarda la interfaz y la renueva 10 veces por segundo, y el numero salia tarde y lejos del golpe. La viñeta no la guarda nunca. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGui(RenderGuiOverlayEvent.Pre event) {
        if (POPS.isEmpty() || event.getOverlay() != VanillaGuiOverlay.VIGNETTE.type()) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SHEET);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f pose = event.getGuiGraphics().pose().last().pose();
        for (Pop pop : POPS) {
            draw(buffer, pose, event.getWindow(), pop);
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableDepthTest();
    }

    private static void draw(BufferBuilder buffer, Matrix4f pose, Window window, Pop pop) {
        Vector4f spot = new Vector4f((float) (pop.at.x - eye.x), (float) (pop.at.y - eye.y), (float) (pop.at.z - eye.z), 1.0F).mul(VIEW);
        if (spot.w < 0.3F || Math.abs(spot.x) > spot.w * 1.2F || Math.abs(spot.y) > spot.w * 1.2F) {
            return;
        }
        float age = pop.age + partial, left = pop.lasts() - age, since = Math.min(age, pop.since + partial);
        float near = Mth.clamp(10.0F / spot.w, 0.55F, 1.35F);
        float high = (pop.critical ? SIZE_CRITICAL : SIZE) * near * beat(age, since), unit = high / CELL_H;
        float flown = 1.0F - (float) Math.exp(-age / 5.5F), fade = Mth.clamp(left / FADE, 0.0F, 1.0F);
        float x = (spot.x / spot.w * 0.5F + 0.5F) * window.getGuiScaledWidth() + pop.side * 20.0F * near * flown;
        float y = (0.5F - spot.y / spot.w * 0.5F) * window.getGuiScaledHeight() - 24.0F * near * flown + 7.0F * near * (1.0F - fade) * (1.0F - fade);
        if (pop.critical && since < 5.0F) { // tiembla al entrar
            float jolt = (5.0F - since) * 0.55F * near;
            x += Mth.sin(age * 9.0F) * jolt;
            y += Mth.cos(age * 11.0F) * jolt * 0.6F;
        }
        int alpha = (int) (fade * 255.0F);
        float icon = pop.kind == Kind.OTHER ? 0.0F : ICON * unit * 0.86F, gap = 1.0F * unit, width = icon + gap; // un golpe comun: el numero solo
        for (int i = 0; i < pop.text.length(); i++) {
            width += WIDE[GLYPHS.indexOf(pop.text.charAt(i))] * unit;
        }
        if (pop.critical) { // el tajo de atras se abre de golpe
            float open = 1.0F - (float) Math.pow(1.0F - Math.min(1.0F, since / 4.0F), 3.0F), wide = width * 1.5F * open;
            quad(buffer, pose, x - wide / 2.0F, y - high * 0.62F, wide, high * 0.95F, 0, CELL_H + ICON, 160, 32, 0x7A0A12, 0x3A0408, (int) (alpha * 0.85F));
        }
        float pen = x - width / 2.0F;
        if (icon > 0.0F) {
            quad(buffer, pose, pen, y - icon * 0.66F, icon, icon, pop.kind.ordinal() * ICON, CELL_H, ICON, ICON, pop.kind.top, pop.kind.bottom, alpha);
        }
        pen += icon + gap;
        for (int i = 0; i < pop.text.length(); i++) {
            int glyph = GLYPHS.indexOf(pop.text.charAt(i));
            quad(buffer, pose, pen - BEARING * unit, y - high * 0.62F, CELL_W * unit, high, glyph * CELL_W, 0, CELL_W, CELL_H, pop.kind.top, pop.kind.bottom, alpha);
            pen += WIDE[glyph] * unit;
        }
    }

    /** El golpe: entra chico, se pasa y se acomoda; con cada golpe que se suma late otra vez. */
    private static float beat(float age, float since) {
        if (age < 2.0F) {
            return Mth.lerp(age / 2.0F, 0.35F, 1.45F);
        }
        float settle = Math.min(1.0F, (since < age ? since : age - 2.0F) / 4.0F);
        return Mth.lerp(1.0F - (1.0F - settle) * (1.0F - settle), since < age ? 1.28F : 1.45F, 1.0F);
    }

    private static void quad(BufferBuilder buffer, Matrix4f pose, float x, float y, float w, float h, int u, int v, int uw, int vh, int top, int bottom, int alpha) {
        float u0 = u / SHEET_W, u1 = (u + uw) / SHEET_W, v0 = v / SHEET_H, v1 = (v + vh) / SHEET_H;
        buffer.vertex(pose, x, y + h, 0.0F).uv(u0, v1).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, alpha).endVertex();
        buffer.vertex(pose, x + w, y + h, 0.0F).uv(u1, v1).color(bottom >> 16 & 255, bottom >> 8 & 255, bottom & 255, alpha).endVertex();
        buffer.vertex(pose, x + w, y, 0.0F).uv(u1, v0).color(top >> 16 & 255, top >> 8 & 255, top & 255, alpha).endVertex();
        buffer.vertex(pose, x, y, 0.0F).uv(u0, v0).color(top >> 16 & 255, top >> 8 & 255, top & 255, alpha).endVertex();
    }
}
