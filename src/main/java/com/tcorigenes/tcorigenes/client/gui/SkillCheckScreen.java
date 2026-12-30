// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SkillCheckPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/** La alarma esta por sonar: una aguja da una vuelta y hay que parar el mecanismo justo en la marca, tres veces seguidas (la rata humana, dos). Fallar una la hace sonar. */
public class SkillCheckScreen extends Screen {
    /** En grados y en grados por segundo, con el pulso peor y con el mejor. */
    private static final float NARROW = 15.0F;
    private static final float WIDE = 44.0F;
    private static final float FAST = 400.0F;
    private static final float SLOW = 235.0F;
    private static final long READY = 900;
    private static final long PAUSE = 450;
    private static final int RADIUS = 46;

    /** Lo que habia abierto (un cofre): vuelve al terminar. */
    @Nullable
    private final Screen before;
    private final int rounds;
    /** Esta amansando un animal, y no frenando una alarma. */
    private final boolean animal;
    private final float zone;
    private final float speed;
    private final RandomSource random = RandomSource.create();
    private long start = Util.getMillis() + READY;
    private float mark;
    private int done;
    private Boolean ended;

    private SkillCheckScreen(float steadiness, int rounds, boolean animal, @Nullable Screen before) {
        super(Component.translatable(animal ? "pa.montura.pulso" : "pa.alarma.pulso"));
        this.animal = animal;
        this.before = before;
        this.rounds = rounds;
        zone = Mth.lerp(steadiness, NARROW, WIDE);
        speed = Mth.lerp(steadiness, FAST, SLOW);
        next();
    }

    public static void open(float steadiness, int rounds, boolean animal) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new SkillCheckScreen(steadiness, rounds, animal, mc.screen));
        play(SoundEvents.TRIPWIRE_CLICK_ON, 0.8F);
    }

    private void next() {
        mark = 110.0F + random.nextFloat() * (225.0F - zone);
    }

    /** Cada acierto achica la marca y apura la aguja. */
    private float width() {
        return zone * (1.0F - 0.12F * done);
    }

    private float angle() {
        return Math.max(0.0F, (Util.getMillis() - start) / 1000.0F * speed * (1.0F + 0.08F * done));
    }

    private void press() {
        if (ended != null || Util.getMillis() < start) {
            return;
        }
        float at = angle();
        if (at < mark || at > mark + width()) {
            end(false);
        } else if (++done == rounds) {
            end(true);
        } else {
            play(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F + 0.25F * done);
            start = Util.getMillis() + PAUSE;
            next();
        }
    }

    private void end(boolean stopped) {
        if (ended == null) {
            ended = stopped;
            start = Util.getMillis();
            play(stopped ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_BREAK, stopped ? 1.4F : 0.6F);
            Networking.sendToServer(new SkillCheckPacket(stopped ? 1.0F : 0.0F, 0, animal));
        }
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    @Override
    public void tick() {
        if (ended == null && angle() > Math.min(360.0F, mark + width() + 25.0F)) {
            end(false); // la dejo pasar
        } else if (ended != null && Util.getMillis() - start > 650) {
            minecraft.setScreen(before);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            press();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        press();
        return true;
    }

    /** Escapar es dejarla sonar. */
    @Override
    public void onClose() {
        end(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x66000000);
        int x = width / 2;
        int y = height / 2;
        int face = ended == null ? 0xFFE8E2D6 : ended ? 0xFF6FE07A : 0xFFE0443A;
        Matrix4f matrix = graphics.pose().last().pose();
        ring(matrix, x, y, RADIUS - 5, RADIUS + 5, 0.0F, 360.0F, 0xB0120A10);
        ring(matrix, x, y, RADIUS - 1, RADIUS + 1, 0.0F, 360.0F, 0xFF5B4A50);
        if (ended == null) {
            ring(matrix, x, y, RADIUS - 5, RADIUS + 5, mark, mark + width(), 0xFFF2F2F2);
            ring(matrix, x, y, RADIUS - 5, RADIUS + 5, mark, mark + 2.0F, 0xFFD4AF37);
            ring(matrix, x, y, 12, RADIUS + 9, angle() - 1.1F, angle() + 1.1F, 0xFFE0342C);
        }
        graphics.drawCenteredString(font, title, x, y - RADIUS - 34, 0xFFD4AF37);
        graphics.drawCenteredString(font, Component.translatable("pa.alarma.pulso.como"), x, y - RADIUS - 22, 0xFFB9AFA6);
        graphics.drawCenteredString(font, ended == null ? done + "/" + rounds : Component.translatable(animal ? ended ? "pa.montura.bien" : "pa.montura.mal" : ended ? "pa.alarma.pulso.bien" : "pa.alarma.pulso.mal").getString(), x, y - 4, face);
    }

    /** Un pedazo de anillo, en grados desde arriba y en el sentido del reloj. */
    private static void ring(Matrix4f matrix, float x, float y, float inner, float outer, float from, float to, int color) {
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int steps = Math.max(1, Mth.ceil((to - from) / 5.0F));
        for (int i = 0; i <= steps; i++) {
            float a = Mth.lerp(i / (float) steps, from, to) * Mth.DEG_TO_RAD;
            buffer.vertex(matrix, x + Mth.sin(a) * outer, y - Mth.cos(a) * outer, 0.0F).color(color).endVertex();
            buffer.vertex(matrix, x + Mth.sin(a) * inner, y - Mth.cos(a) * inner, 0.0F).color(color).endVertex();
        }
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
    }
}
