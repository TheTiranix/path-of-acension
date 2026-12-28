// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.compat.MagicBalance;
import com.tcorigenes.tcorigenes.core.capability.event.GeneralDamageRules;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.SpellMathPacket;
import com.tcorigenes.tcorigenes.weapon.ArmorSetBonus;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * Por cuanto se multiplica de verdad un hechizo de cada escuela: la etapa del juego, la raza y la clase, las armaduras divinas y el sueño. Todo eso lo sabe el servidor,
 * que se lo cuenta al cliente cuando cambia, para el "daño efectivo" de la descripcion (client.SpellBaseDamage).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class SpellMath {
    /** Las escuelas de Iron's Spellbooks con elemento; la ultima cuenta es la de toda la demas magia. */
    public static final List<String> SCHOOLS = List.of("fire", "ice", "lightning", "holy", "ender", "nature");
    private static final Map<UUID, float[]> SENT = new HashMap<>();

    private SpellMath() {
    }

    private static float[] factors(ServerPlayer player) {
        double all = MagicBalance.damageMultiplier(player) * GeneralDamageRules.spellMultiplier(player) * SleepDebt.strength(player);
        float[] out = new float[SCHOOLS.size() + 1];
        Arrays.fill(out, (float) all);
        for (int i = 0; i < SCHOOLS.size(); i++) {
            var element = SpellElemental.elementOf(player, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", SCHOOLS.get(i) + "_magic"));
            if (element != null) {
                out[i] *= (float) ArmorSetBonus.multiplier(player, element);
            }
        }
        return out;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            float[] now = factors(player);
            if (!Arrays.equals(now, SENT.put(player.getUUID(), now))) {
                Networking.sendToPlayer(player, new SpellMathPacket(now));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
