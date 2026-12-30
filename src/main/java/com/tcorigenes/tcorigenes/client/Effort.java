// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.client;

import com.mojang.logging.LogUtils;
import com.tcorigenes.tcorigenes.core.ImpulsedStrike;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Pegar, picar y nadar rapido tambien gastan la estamina de ParCool. Correr a fondo gasta 40 por segundo; nadar rapido, lo mismo; picar, 3; y cada golpe que
 * acierta, 8; el impulsado, lo de cinco, acierte o no. Por reflexion, como la barra (HudOverrides): ParCool puede no estar.
 */
@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public final class Effort {
    private static final int HIT = 8, IMPULSE = HIT * 5, SWIM = 2;
    private static Method staminaOf, consume, skillsOf, skill, isDoing;
    private static Class<?> fastSwim;
    private static boolean missing;

    private Effort() {
    }

    private static boolean isReady() {
        if (staminaOf == null && !missing) {
            missing = !ModList.get().isLoaded("parcool");
            if (!missing) {
                try {
                    Class<?> stamina = Class.forName("com.alrex.parcool.api.Stamina"), skills = Class.forName("com.alrex.parcool.common.capability.Parkourability");
                    fastSwim = Class.forName("com.alrex.parcool.common.action.impl.FastSwim");
                    consume = stamina.getMethod("consume", int.class);
                    skillsOf = skills.getMethod("get", Player.class);
                    skill = skills.getMethod("get", Class.class);
                    isDoing = fastSwim.getMethod("isDoing");
                    staminaOf = stamina.getMethod("get", Player.class);
                } catch (ReflectiveOperationException e) {
                    missing = true;
                    LogUtils.getLogger().warn("[tcorigenes] Esta version de ParCool no deja gastar estamina", e);
                }
            }
        }
        return !missing;
    }

    /** Le llega cada golpe que acierta (TirePacket). */
    public static void hit() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !ImpulsedStrike.isStriking(player)) { // el impulsado ya se cobro entero
            spend(HIT);
        }
    }

    static void impulse() {
        spend(IMPULSE);
    }

    private static void spend(int amount) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || !isReady()) {
            return;
        }
        try {
            Object stamina = staminaOf.invoke(null, player);
            if (stamina != null) {
                consume.invoke(stamina, amount);
            }
        } catch (ReflectiveOperationException e) {
            missing = true;
        }
    }

    /** El nado rapido de ParCool ya gasta por su cuenta. */
    private static boolean isFastSwimming(LocalPlayer player) {
        try {
            Object skills = isReady() ? skillsOf.invoke(null, player) : null, swim = skills == null ? null : skill.invoke(skills, fastSwim);
            return swim != null && (boolean) isDoing.invoke(swim);
        } catch (ReflectiveOperationException e) {
            missing = true;
            return false;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.isPaused()) {
            return;
        }
        if (mc.gameMode != null && mc.gameMode.isDestroying() && mc.player.tickCount % 6 == 0) {
            spend(1);
        }
        if (mc.player.isSwimming() && mc.player.isSprinting() && !isFastSwimming(mc.player)) {
            spend(SWIM);
        }
    }
}
