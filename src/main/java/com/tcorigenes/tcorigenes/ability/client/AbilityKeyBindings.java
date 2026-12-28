// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.ability.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tcorigenes.tcorigenes.ability.network.ActivateAbilityPacket;
import com.tcorigenes.tcorigenes.ability.network.ActivateRacialAbilityPacket;
import com.tcorigenes.tcorigenes.client.HudConfig;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.OpenProfilePacket;
import com.tcorigenes.tcorigenes.networking.packet.ToggleKeresShadowsPacket;
import com.tcorigenes.tcorigenes.progression.client.SkillTreeScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "tcorigenes", value = Dist.CLIENT)
public class AbilityKeyBindings {
    public static final KeyMapping ACTIVATE_ABILITY = new KeyMapping(
            "key.tcorigenes.activate_ability", InputConstants.Type.KEYSYM, InputConstants.KEY_G, "key.categories.tcorigenes");

    public static final KeyMapping OPEN_ABILITY_TREE = new KeyMapping(
            "key.tcorigenes.open_ability_tree", InputConstants.Type.KEYSYM, InputConstants.KEY_H, "key.categories.tcorigenes");

    public static final KeyMapping ACTIVATE_RACIAL = new KeyMapping(
            "key.tcorigenes.activate_racial", InputConstants.Type.KEYSYM, InputConstants.KEY_J, "key.categories.tcorigenes");

    /** Segun el arma en la mano: las lanzas negras de la Keres (ver KeresShadowControl) o el rayo que cae al golpear. */
    public static final KeyMapping TOGGLE_KERES_SHADOWS = new KeyMapping(
            "key.tcorigenes.toggle_keres_shadows", InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.tcorigenes");

    /** El golpe barre a todos o le pega solo al que se apunta. */
    public static final KeyMapping TOGGLE_SWEEP = new KeyMapping(
            "key.tcorigenes.toggle_sweep", InputConstants.Type.KEYSYM, InputConstants.KEY_COMMA, "key.categories.tcorigenes");

    /** Un golpe critico que empuja hacia adelante (ver client.ImpulseKey). La tecla a la izquierda del 1. */
    public static final KeyMapping IMPULSED_STRIKE = new KeyMapping(
            "key.tcorigenes.impulsed_strike", InputConstants.Type.KEYSYM, InputConstants.KEY_GRAVE, "key.categories.tcorigenes");

    /** Con el inventario abierto, mantenerla sobre un objeto enseña a hacerlo (ver client.AnalyzeKey). */
    public static final KeyMapping ANALYZE = new KeyMapping(
            "key.tcorigenes.analyze", KeyConflictContext.GUI, InputConstants.Type.KEYSYM, InputConstants.KEY_SEMICOLON, "key.categories.tcorigenes");

    /** Abre la pantalla de perfil del personaje (raza, clase, progresion, favor y opciones de interfaz). */
    public static final KeyMapping OPEN_PROFILE = new KeyMapping(
            "key.tcorigenes.open_profile", InputConstants.Type.KEYSYM, InputConstants.KEY_O, "key.categories.tcorigenes");

    /** Se registra explicitamente en el bus del mod (ver TCOrigenes): asi las teclas siempre aparecen en Controles. */
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(ACTIVATE_ABILITY);
        event.register(OPEN_ABILITY_TREE);
        event.register(ACTIVATE_RACIAL);
        event.register(TOGGLE_KERES_SHADOWS);
        event.register(TOGGLE_SWEEP);
        event.register(IMPULSED_STRIKE);
        event.register(OPEN_PROFILE);
        event.register(ANALYZE);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (ACTIVATE_ABILITY.consumeClick()) {
            Networking.sendToServer(new ActivateAbilityPacket());
        }
        while (OPEN_PROFILE.consumeClick()) {
            var self = Minecraft.getInstance();
            if (self.player != null && self.screen == null) {
                Networking.sendToServer(new OpenProfilePacket());
            }
        }
        while (OPEN_ABILITY_TREE.consumeClick()) {
            SkillTreeScreen.open();
        }
        while (TOGGLE_SWEEP.consumeClick()) {
            HudConfig.toggle(HudConfig.SWEEP);
            Minecraft.getInstance().gui.setOverlayMessage(Component.translatable(HudConfig.SWEEP.get() ? "pa.barrido.si" : "pa.barrido.no"), false);
        }
        while (TOGGLE_KERES_SHADOWS.consumeClick()) {
            Networking.sendToServer(new ToggleKeresShadowsPacket(true));
        }
        while (ACTIVATE_RACIAL.consumeClick()) {
            Networking.sendToServer(new ActivateRacialAbilityPacket());
        }
    }
}
