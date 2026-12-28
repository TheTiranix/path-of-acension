// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tudominio.elementaldamage.ModAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que hacen los puntos de sigilo. Rinden cada vez menos: s / (s + 50), o sea que 50 puntos dan la mitad de todo lo posible y 200 el 80%, y nunca se llega a
 * ser invisible. Los dan la rata humana, el arquero y el afijo "sigiloso" de las armaduras (data/tcorigenes/affixes).
 */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class Stealth {
    private static final double HALF = 50.0;
    /** Lo maximo a lo que se acercaria con infinitos puntos. */
    private static final double UNSEEN = 0.70, QUIET = 0.60, STEADY = 0.60;

    private Stealth() {
    }

    private static double share(Player player) {
        double points = player.getAttribute(ModAttributes.STEALTH.get()) == null ? 0.0 : player.getAttributeValue(ModAttributes.STEALTH.get());
        return points / (points + HALF);
    }

    /** Cuanto menos lejos lo ven, de 0 a 1. Se multiplica con agacharse y con la invisibilidad. */
    public static double unseen(Player player) {
        return UNSEEN * share(player);
    }

    /** La chance de que la alarma ni se entere. */
    public static double quiet(Player player) {
        return QUIET * share(player);
    }

    /** Lo que suma al pulso en la prueba de la alarma (Alarm). */
    public static double steady(Player player) {
        return STEADY * share(player);
    }

    /** Por aca pasan los monstruos al buscar a quien atacar y los guardias al mirar (Crimes.sees). */
    @SubscribeEvent
    public static void onLook(LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player) {
            event.modifyVisibility(1.0 - unseen(player));
        }
    }
}
