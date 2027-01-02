// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** La cordura en cero, del lado del que la sufre: la vista se tuerce, la mano pega sola y no cuando se le pide, y los pies se van para cualquier lado. Ver core.Madness. */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class Mad {
    /** De cada golpe que quiere dar, cuantos no salen. */
    private static final float DEAF = 0.45F;
    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Integer, Integer> STAGES = new HashMap<>();
    static ShaderInstance shader;
    private static int clock, blow = 60, stumble = 50, stray;
    private static float way, seen, wasSeen;
    /** El golpe que viene es de ella, no de el. */
    private static boolean own;

    private Mad() {
    }

    public static void set(int player, int stage) {
        if (stage == 0) {
            STAGES.remove(player);
        } else {
            STAGES.put(player, stage);
        }
    }

    private static int stage() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 0 : STAGES.getOrDefault(player.getId(), 0);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STAGES.clear();
        seen = wasSeen = 0.0F;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.START || mc.isPaused() || mc.player == null) {
            return;
        }
        int stage = stage();
        wasSeen = seen;
        seen = Mth.lerp(0.05F, seen, stage == 0 ? 0.0F : 0.45F + 0.18F * stage);
        if (stage == 0) {
            return;
        }
        clock++;
        if (--blow <= 0 && mc.screen == null) {
            blow = 30 + RANDOM.nextInt(150 - 30 * stage);
            own = true;
            KeyMapping.click(mc.options.keyAttack.getKey());
        }
        if (stray > 0) {
            stray--;
        } else if (--stumble <= 0) {
            stumble = 40 + RANDOM.nextInt(160 - 35 * stage);
            stray = 6 + RANDOM.nextInt(14);
            way = RANDOM.nextFloat() * Mth.TWO_PI;
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (stage() == 0 || !event.isAttack()) {
            return;
        }
        if (own) {
            own = false;
        } else if (RANDOM.nextFloat() < DEAF) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onMove(MovementInputUpdateEvent event) {
        if (stage() > 0 && stray > 0) {
            Input input = event.getInput();
            input.forwardImpulse = Mth.cos(way);
            input.leftImpulse = Mth.sin(way);
            input.up = input.forwardImpulse > 0.0F;
        }
    }

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (seen < 0.02F) {
            return;
        }
        float time = clock + (float) event.getPartialTick(), jerk = seen * (0.5F + 0.5F * Mth.sin(time * 0.07F));
        event.setRoll(event.getRoll() + seen * (5.0F * Mth.sin(time * 0.041F) + 1.2F * Mth.sin(time * 1.7F) * jerk));
        event.setYaw(event.getYaw() + 0.9F * jerk * Mth.sin(time * 2.3F));
        event.setPitch(event.getPitch() + 0.9F * jerk * Mth.sin(time * 1.9F + 1.0F));
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (seen > 0.02F) {
            event.setFOV(event.getFOV() * (1.0 + 0.09 * seen * Math.sin((clock + event.getPartialTick()) * 0.053)));
        }
    }

    /** Tiembla de verdad: lo ven todos. */
    @SubscribeEvent
    public static void onRender(RenderPlayerEvent.Pre event) {
        int stage = STAGES.getOrDefault(event.getEntity().getId(), 0);
        if (stage > 0) {
            float shake = 0.012F + 0.008F * stage;
            event.getPoseStack().translate((RANDOM.nextFloat() - 0.5F) * 2.0F * shake, 0.0F, (RANDOM.nextFloat() - 0.5F) * 2.0F * shake);
        }
    }

    /** Encima del mundo y debajo de la interfaz (ver BurntSightMixin). */
    public static void draw(float partialTick) {
        float amount = Mth.lerp(partialTick, wasSeen, seen);
        if (shader == null || amount < 0.01F) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        shader.safeGetUniform("Mad").set(amount, (clock % 24000 + partialTick) / 20.0F, (float) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight()), 0.0F);
        ScreenPass.draw(shader, false);
    }
}
