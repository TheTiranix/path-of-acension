// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tcorigenes.tcorigenes.core.Watchers;
import com.tcorigenes.tcorigenes.core.Watchers.State;
import com.tcorigenes.tcorigenes.networking.packet.WatchedPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * El ojo del sigilo, debajo de la mira. Cerrado, nadie lo ve; se abre a medida que estan por verlo; ambar, lo perdieron y lo buscan; rojo, lo tienen. Mira para el lado del que mejor lo ve.
 * Agachado esta siempre; parado aparece solo un rato, cuando lo detectan o lo pierden. La cuenta es de core/Watchers y el dibujo de tools/gen_stealth_eye.py.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class StealthEye implements IGuiOverlay {
    private static final ResourceLocation SHEET = new ResourceLocation("tcorigenes", "textures/gui/hud/stealth_eye.png");
    private static final int WIDTH = 32, HEIGHT = 24, OPENS = 8, BELOW = 28;
    /** Lo que queda en pantalla estando parado, y lo que dura el sobresalto al ser detectado. */
    private static final int LINGERS = 70, STARTLE = 9;
    private static final int BLINK = 4;

    private static State state = State.HIDDEN;
    private static float seen;
    private static int who = -1;
    private static int since = LINGERS;
    private static int blink = 60;
    private static float open, openBefore, shown, shownBefore;

    public static void receive(WatchedPacket packet) {
        boolean news = packet.state() != state && (packet.state().ordinal() >= State.SEARCHED.ordinal() || state.ordinal() >= State.SEARCHED.ordinal());
        since = news ? 0 : since;
        state = packet.state();
        seen = packet.seen() / (float) Watchers.STEPS;
        who = packet.who();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Player player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || player == null || Minecraft.getInstance().isPaused()) {
            return;
        }
        since++;
        if (--blink < 0) {
            blink = 50 + player.getRandom().nextInt(70);
        }
        float goal = switch (state) {
            case HIDDEN -> 0.0F;
            case SEEN -> 0.15F + 0.6F * seen;
            case SEARCHED -> 0.62F;
            case DETECTED -> 1.0F;
        };
        openBefore = open;
        open += ((blink < BLINK && state != State.DETECTED ? Math.min(goal, 0.05F) : goal) - open) * (state == State.DETECTED ? 0.6F : 0.35F);
        shownBefore = shown;
        shown = Mth.approach(shown, !player.isSpectator() && !player.isCreative() && !player.isSleeping() && (player.isShiftKeyDown() || since < LINGERS) ? 1.0F : 0.0F, 0.12F);
    }

    /** -1 si el que lo ve esta a la izquierda, 1 a la derecha, 0 adelante. Buscando, mira para todos lados. */
    private static int gaze(Player player, float partialTick) {
        if (state == State.SEARCHED) {
            return new int[] {-1, 0, 1, 0}[since / 13 % 4];
        }
        Entity watcher = player.level().getEntity(who);
        if (watcher == null) {
            return 0;
        }
        double toward = Math.toDegrees(Mth.atan2(watcher.getZ() - player.getZ(), watcher.getX() - player.getX())) - 90.0;
        float side = Mth.wrapDegrees((float) toward - player.getViewYRot(partialTick));
        return Math.abs(side) < 22.0F ? 0 : side < 0.0F ? -1 : 1;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Player player = Minecraft.getInstance().player;
        float alpha = Mth.lerp(partialTick, shownBefore, shown);
        if (player == null || alpha <= 0.02F) {
            return;
        }
        int step = Mth.clamp(Math.round(Mth.lerp(partialTick, openBefore, open) * (OPENS - 1)), 0, OPENS - 1);
        int row = switch (state) {
            case HIDDEN, SEEN -> 0;
            case SEARCHED -> 3;
            case DETECTED -> 6;
        } + 1 + gaze(player, partialTick);
        float age = since + partialTick;
        boolean startled = state == State.DETECTED && age < STARTLE;
        float left = Math.max(0.0F, 1.0F - age / STARTLE);
        RenderSystem.enableBlend();
        if (startled) { // el sobresalto: un eco que se agranda y se va
            draw(g, width, height, step, row, 1.0F + 0.9F * (1.0F - left), alpha * left * 0.5F, 0);
        }
        float beat = state == State.DETECTED ? 1.0F + 0.05F * Math.max(0.0F, Mth.sin(age * 0.42F)) : 1.0F;
        draw(g, width, height, step, row, beat + (startled ? 0.35F * left : 0.0F), alpha * (state == State.HIDDEN ? 0.55F : 0.9F), startled ? since % 2 * 2 - 1 : 0);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void draw(GuiGraphics g, int width, int height, int step, int row, float scale, float alpha, int shake) {
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.pose().pushPose();
        g.pose().translate(width / 2.0F + shake, height / 2.0F + BELOW, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.blit(SHEET, -WIDTH / 2, -HEIGHT / 2, step * WIDTH, row * HEIGHT, WIDTH, HEIGHT, WIDTH * OPENS, HEIGHT * 9);
        g.pose().popPose();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        state = State.HIDDEN;
        since = LINGERS;
        who = -1;
        open = shown = 0.0F;
    }
}
