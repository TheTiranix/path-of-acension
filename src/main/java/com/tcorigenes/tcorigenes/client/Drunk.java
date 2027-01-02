// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tcorigenes.tcorigenes.core.Drunkenness;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.lwjgl.glfw.GLFW;

/** La borrachera (core.Drunkenness): la cabeza se va de un lado al otro, se ve borroso, y los golpes y los pasos salen tarde. Lo borroso y el paso los termina Drowsy, que ya lo hacia. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class Drunk {
    /** Por nivel: grados que se inclina, cuanto se nubla, ticks de atraso y cuanto se desvia al caminar. */
    private static final float[] TILT = {0.0F, 3.0F, 8.0F, 15.0F, 23.0F, 30.0F}, BLUR = {0.0F, 0.10F, 0.40F, 0.75F, 1.10F, 1.40F}, SWAY = {0.0F, 0.0F, 0.18F, 0.36F, 0.60F, 0.75F};
    private static final int[] LAG = {0, 1, 3, 6, 10, 12};

    private record Press(int clicks, boolean down) {
    }

    private static final Deque<Press> HITS = new ArrayDeque<>(), USES = new ArrayDeque<>();
    private static float tilt, wasTilt, blur, wasBlur;
    private static int clock;

    private Drunk() {
    }

    static int level() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null || mc.player.isSpectator() ? 0 : Drunkenness.level(mc.player);
    }

    static int lag() {
        return LAG[level()];
    }

    static float sway() {
        return SWAY[level()];
    }

    static float blur(float partialTick) {
        return Mth.lerp(partialTick, wasBlur, blur);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) // antes de que alguien lea las teclas
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.START || mc.isPaused()) {
            return;
        }
        int level = level();
        clock++;
        wasTilt = tilt;
        wasBlur = blur;
        tilt = Mth.lerp(0.03F, tilt, TILT[level]);
        // no es parejo: se aclara y se vuelve a ir
        blur = Mth.lerp(0.05F, blur, BLUR[level] * (0.75F + 0.25F * Mth.sin(clock * 0.06F)));
        late(mc, mc.options.keyAttack, HITS, LAG[level]);
        late(mc, mc.options.keyUse, USES, LAG[level]);
    }

    /** Los clics llegan con atraso: se guardan los de ahora y se sueltan los de hace un rato. */
    private static void late(Minecraft mc, KeyMapping key, Deque<Press> queue, int lag) {
        if (lag == 0 || mc.player == null || mc.screen != null) {
            if (!queue.isEmpty()) {
                queue.clear();
                key.setDown(mc.screen == null && isPressed(mc, key));
            }
            return;
        }
        int clicks = 0;
        while (key.consumeClick()) {
            clicks++;
        }
        queue.addLast(new Press(clicks, isPressed(mc, key)));
        Press then = queue.size() > lag ? queue.removeFirst() : new Press(0, false);
        while (queue.size() > lag) {
            queue.removeFirst();
        }
        key.setDown(then.down);
        for (int i = 0; i < then.clicks; i++) {
            KeyMapping.click(key.getKey());
        }
    }

    private static boolean isPressed(Minecraft mc, KeyMapping key) {
        long window = mc.getWindow().getWindow();
        int code = key.getKey().getValue();
        return code >= 0 && (key.getKey().getType() == InputConstants.Type.MOUSE ? GLFW.glfwGetMouseButton(window, code) == GLFW.GLFW_PRESS : InputConstants.isKeyDown(window, code));
    }

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        float now = Mth.lerp((float) event.getPartialTick(), wasTilt, tilt);
        if (now > 0.05F) {
            double time = (clock + event.getPartialTick()) / 20.0;
            event.setRoll(event.getRoll() + now * (float) (0.75 * Math.sin(time * 0.85) + 0.25 * Math.sin(time * 1.9 + 1.0)));
            event.setPitch(event.getPitch() + now * 0.12F * (float) Math.sin(time * 1.1 + 2.0));
        }
    }
}
