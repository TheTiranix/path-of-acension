// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.compat.LoadTips;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.apache.logging.log4j.LogManager;

/**
 * La barra de abajo de la pantalla mientras se entra a un mundo, en lugar del porcentaje y del cuadrado de chunks (LevelLoadingScreenMixin los saca). Es una sola desde que se elige el mundo hasta que se ve:
 * avanza segun lo que tardo la ultima vez, porque el porcentaje de Minecraft solo cuenta los chunks del comienzo. El fondo es de la pantalla, asi que se ve la foto del mundo de Smooth World Loading Screen.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class LoadBar {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("tcorigenes-carga.txt");
    private static final long REPAINT = 200L, USUAL = 45_000L;
    private static final int SIDE = 24, HEIGHT = 8, GAP = 6;
    private static long start, expected, painted, spent;
    private static boolean painting;
    private static Method runTick;

    private LoadBar() {
    }

    private static boolean starts(Screen screen) {
        return screen instanceof LevelLoadingScreen || screen instanceof GenericDirtMessageScreen && screen.getTitle().getContents() instanceof TranslatableContents title
                && (title.getKey().startsWith("selectWorld.") || title.getKey().startsWith("createWorld."));
    }

    private static boolean loading(Screen screen) {
        return screen instanceof ProgressScreen || screen instanceof ReceivingLevelScreen || starts(screen);
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        if (start == 0L && starts(event.getScreen())) {
            start = Util.getMillis();
            expected = lastTime();
            spent = 0L;
        }
        if (start != 0L && loading(event.getScreen())) {
            painted = Util.getMillis();
            int width = event.getScreen().width, tips = ModList.get().isLoaded("aether") ? LoadTips.height(Minecraft.getInstance().font, width) : 0;
            draw(event.getGuiGraphics(), width, event.getScreen().height - Math.max(tips, GAP) - GAP, part(painted - start));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || start == 0L || loading(mc.screen)) {
            return;
        }
        if (mc.level != null) {
            long took = Util.getMillis() - start;
            LogManager.getLogger().info("[tcorigenes] Entrar al mundo tardo {} ms, {} de ellos en redibujar la barra", took, spent);
            try {
                Files.writeString(FILE, Long.toString(took));
            } catch (IOException e) {
                LogManager.getLogger().warn("[tcorigenes] No se pudo anotar cuanto tardo la carga", e);
            }
        }
        start = 0L;
    }

    private static long lastTime() {
        try {
            return Math.max(5_000L, Long.parseLong(Files.readString(FILE).trim()));
        } catch (IOException | NumberFormatException e) {
            return USUAL;
        }
    }

    /** Hasta el 90% va con el reloj; si tarda mas que la ultima vez, el resto se llena cada vez mas lento, sin llegar. */
    private static double part(long passed) {
        double time = passed / (double) expected;
        return time < 0.9 ? time : 0.9 + 0.1 * (1.0 - Math.exp(0.9 - time));
    }

    /** Siempre arriba de los consejos. */
    private static void draw(GuiGraphics g, int width, int y1, double part) {
        int x0 = SIDE, x1 = width - SIDE, y0 = y1 - HEIGHT, to = x0 + 2 + (int) Math.round((x1 - x0 - 4) * part);
        g.fill(x0, y0, x1, y1, 0xFF000000);
        g.fill(x0 + 1, y0, x1 - 1, y1, 0xFF4A141B);
        g.fill(x0, y0 + 1, x1, y1 - 1, 0xFF4A141B);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF0D0507);
        g.fillGradient(x0 + 2, y0 + 2, to, y1 - 2, 0xFFD9364B, 0xFF7C1020);
        if (to > x0 + 3) {
            g.fill(to - 1, y0 + 2, to, y1 - 2, 0xFFFFB0A0);
        }
    }

    /** Para los trabajos largos del hilo de dibujo, que dejan la pantalla quieta: la vuelve a dibujar si ya paso un rato. Es lo mismo que hace Minecraft al cambiar de mundo (un cuadro sin ticks). */
    public static void pulse() {
        Minecraft mc = Minecraft.getInstance();
        if (start == 0L || painting || Util.getMillis() - painted < REPAINT || !mc.isSameThread() || !loading(mc.screen)) {
            return;
        }
        painting = true;
        long from = Util.getMillis();
        try {
            if (runTick == null) {
                runTick = ObfuscationReflectionHelper.findMethod(Minecraft.class, "m_91383_", boolean.class);
            }
            runTick.invoke(mc, false);
        } catch (ReflectiveOperationException e) {
            LogManager.getLogger().warn("[tcorigenes] No se pudo redibujar la carga", e);
            start = 0L;
        } finally {
            painting = false;
            painted = Util.getMillis();
            spent += painted - from;
        }
    }
}
