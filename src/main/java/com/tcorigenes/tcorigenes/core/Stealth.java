// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tudominio.elementaldamage.ModAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Lo que hacen los puntos de sigilo. Rinden cada vez menos: s / (s + 50), o sea que 50 puntos dan la mitad de todo lo posible y 200 el 80%, y nunca se llega a
 * ser invisible. Los dan la rata humana, el arquero y el afijo "sigiloso" de las armaduras (data/tcorigenes/affixes). Cuentan hasta 100; a la rata, hasta 200, y todo
 * lo que gane aparte de lo suyo le rinde la mitad mas. Ademas a ella la ven desde menos lejos y a los guardias les cuesta mas darse cuenta de lo que lleva.
 */
@Mod.EventBusSubscriber(modid = "tcorigenes")
public final class Stealth {
    private static final double HALF = 50.0;
    /** Lo maximo a lo que se acercaria con infinitos puntos. */
    private static final double UNSEEN = 0.70, QUIET = 0.60, STEADY = 0.60;
    private static final double MOST = 100.0, MOST_RAT = 200.0, RAT_GAIN = 0.5;

    private Stealth() {
    }

    /** Los puntos que valen, con el tope de su raza. */
    public static double points(Player player) {
        double all = player.getAttribute(ModAttributes.STEALTH.get()) == null ? 0.0 : player.getAttributeValue(ModAttributes.STEALTH.get());
        return RatRules.isRat(player) ? Math.min(MOST_RAT, all + Math.max(0.0, all - RatRules.STEALTH) * RAT_GAIN) : Math.min(MOST, all);
    }

    private static double share(Player player) {
        double points = points(player);
        return points / (points + HALF);
    }

    /** Cuanto mas tarda un guardia en sospechar de lo que lleva encima. */
    public static double slowsSuspicion(Player player) {
        return RatRules.isRat(player) ? 1.3 : 1.0;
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
            event.modifyVisibility((1.0 - unseen(player)) * (RatRules.isRat(player) ? 0.8 : 1.0));
        }
    }
}
