// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.tcorigenes.tcorigenes.client.gui.FaintScreen;
import com.tcorigenes.tcorigenes.core.Drunkenness;
import com.tcorigenes.tcorigenes.core.SleepDebt;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Como se siente no dormir (las etapas son las de core.SleepDebt): parpados pesados y vista doble, pulso flojo, cabezadas, y al final un cuerpo que responde tarde. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class Drowsy {
    /** Desde que etapa se ve mal y cabecea, y desde cual ademas el cuerpo no obedece. */
    private static final int BLURRED = 3, BROKEN = 4;
    /** Medio segundo. */
    private static final int LAG = 10;

    private record Held(float forward, float left, boolean up, boolean down, boolean leftKey, boolean rightKey, boolean jump, boolean sneak) {
    }

    private static final RandomSource RANDOM = RandomSource.create();
    private static final Deque<Held> LATE = new ArrayDeque<>();
    static ShaderInstance shader;
    private static int stage;
    private static int clock;
    /** La cabezada: cuantos ticks lleva (-1: despierto), cuanto dura, cuanto falta para la proxima, y hacia donde se le va el cuerpo. */
    private static int nod = -1, length, next = 400;
    private static float astray;
    private static float lids, wereLids, blur, wereBlur;

    private Drowsy() {
    }

    public static void setStage(int now) {
        stage = now;
        next = Math.min(next, untilNod());
    }

    private static int untilNod() {
        return stage >= BROKEN ? 300 + RANDOM.nextInt(400) : 1200 + RANDOM.nextInt(1200);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = 0;
        nod = -1;
        lids = wereLids = blur = wereBlur = 0.0F;
        LATE.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.START || mc.isPaused() || mc.player == null) {
            return;
        }
        clock++;
        boolean bad = stage >= BLURRED && !mc.player.isSleeping();
        if (!bad) {
            nod = -1;
        } else if (nod >= 0) {
            nod = nod + 1 >= length ? -1 : nod + 1;
        } else if (--next <= 0) {
            nod = 0;
            length = stage >= BROKEN ? 48 + RANDOM.nextInt(26) : 28 + RANDOM.nextInt(8);
            astray = (RANDOM.nextFloat() - 0.5F) * 2.4F;
            next = untilNod();
        }
        if (isOut()) {
            letGo(mc.options.keyAttack);
            letGo(mc.options.keyUse);
        }
        wereLids = lids;
        wereBlur = blur;
        blur = Mth.lerp(0.04F, blur, !bad ? 0.0F : stage >= BROKEN ? 1.0F : 0.55F);
        float heavy = !bad ? 0.0F : stage >= BROKEN ? 0.30F : 0.16F, slowBlink = Math.floorMod(clock, stage >= BROKEN ? 90 : 130) < 9 ? 0.75F : 0.0F;
        float aim = nod < 0 ? Math.max(heavy, bad ? slowBlink : 0.0F) : nod < length - 10 ? 1.0F : heavy;
        lids = Mth.lerp(aim > lids ? 0.28F : 0.22F, lids, aim);
    }

    /** En medio de una cabezada, con los ojos ya cerrados. */
    private static boolean isOut() {
        return nod > 8 && nod < length - 8;
    }

    private static void letGo(KeyMapping key) {
        key.setDown(false);
        while (key.consumeClick()) {
            // se pierde
        }
    }

    /** El pulso: la vista se va sola, de a poco; cabeceando, la cabeza cae. */
    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.phase != TickEvent.Phase.START || player == null || stage < BLURRED || mc.isPaused() || mc.screen != null || player.isSleeping()) {
            return;
        }
        double time = (clock + event.renderTickTime) / 20.0, seconds = mc.getDeltaFrameTime() / 20.0, sway = (stage >= BROKEN ? 2.6 : 1.3) * seconds;
        double yaw = (Math.sin(time * 0.9) + Math.sin(time * 0.37 + 2.0)) * sway, pitch = (Math.sin(time * 0.7 + 1.0) + Math.sin(time * 0.29)) * sway * 0.6;
        if (nod >= 0 && nod < length - 10) {
            pitch += 14.0 * seconds;
        }
        player.turn(yaw / 0.15, pitch / 0.15); // turn cuenta en movimientos del mouse
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        int lag = Math.max(stage < BROKEN ? 0 : LAG, Drunk.lag());
        if (lag == 0) {
            LATE.clear();
        } else {
            LATE.addLast(new Held(input.forwardImpulse, input.leftImpulse, input.up, input.down, input.left, input.right, input.jumping, input.shiftKeyDown));
            Held then = LATE.size() > lag ? LATE.removeFirst() : new Held(0.0F, 0.0F, false, false, false, false, false, false);
            while (LATE.size() > lag) {
                LATE.removeFirst(); // se le esta pasando: el atraso se achica
            }
            set(input, then.forward, then.left);
            input.up = then.up;
            input.down = then.down;
            input.left = then.leftKey;
            input.right = then.rightKey;
            input.jumping = then.jump;
            input.shiftKeyDown = then.sneak;
        }
        if (stage < BLURRED && Drunk.sway() == 0.0F) {
            return;
        }
        if (isOut()) {
            input.jumping = false;
            if (stage >= BROKEN) { // el cuerpo sigue solo, para cualquier lado
                set(input, 0.7F * Mth.cos(astray), 0.7F * Mth.sin(astray));
                input.up = true;
            } else {
                set(input, 0.0F, 0.0F);
                input.up = input.down = input.left = input.right = false;
            }
        } else if (input.forwardImpulse != 0.0F || input.leftImpulse != 0.0F) { // no camina derecho
            float off = Mth.sin(clock * 0.045F) * Mth.sin(clock * 0.017F + 1.0F) * Math.max(stage >= BROKEN ? 0.50F : stage >= BLURRED ? 0.30F : 0.0F, Drunk.sway()), cos = Mth.cos(off), sin = Mth.sin(off);
            set(input, input.forwardImpulse * cos - input.leftImpulse * sin, input.leftImpulse * cos + input.forwardImpulse * sin);
        }
    }

    private static void set(Input input, float forward, float left) {
        input.forwardImpulse = forward;
        input.leftImpulse = left;
    }

    /** Desmayado no hay boton de levantarse. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getNewScreen() instanceof InBedChatScreen && player != null && (stage == SleepDebt.FAINTS || Drunk.level() >= Drunkenness.FAINTS)
                && player.getSleepingPos().filter(pos -> !player.level().getBlockState(pos).is(BlockTags.BEDS)).isPresent()) {
            event.setNewScreen(new FaintScreen());
        }
    }

    /** Encima del mundo y debajo de la interfaz (ver BurntSightMixin). */
    public static void draw(float partialTick) {
        float shut = Mth.lerp(partialTick, wereLids, lids), blurred = Math.max(Mth.lerp(partialTick, wereBlur, blur), Drunk.blur(partialTick));
        if (shader == null || shut < 0.01F && blurred < 0.01F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        shader.safeGetUniform("Drowsy").set(blurred, shut, (clock % 24000 + partialTick) / 20.0F, (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()));
        ScreenPass.draw(shader, false);
    }
}
