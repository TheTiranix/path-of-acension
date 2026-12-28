// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.elementaldamage;

import com.tcorigenes.tcorigenes.core.WeakPointManager;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.DamagePopPacket;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/**
 * Los carteles de daño: cada elemento con cuanto fue de ESE tipo, el critico, y lo demas como un numero solo. Desde aca se avisa: lo dibuja cada cliente (client.DamagePops). Antes cada cartel era un soporte de armadura invisible.
 */
public final class ElementalDamageIndicator {
    /** En el orden de client.DamagePops.Kind. */
    private static final List<ResourceKey<DamageType>> KINDS = List.of(ModDamageTypes.FIRE_ELEMENTAL, ModDamageTypes.ICE, ModDamageTypes.WATER_ELEMENTAL, ModDamageTypes.LIGHT, ModDamageTypes.ENDER_ELEMENTAL,
            ModDamageTypes.LUNAR, ModDamageTypes.EARTH, ModDamageTypes.AIR, ModDamageTypes.ELECTRIC, ModDamageTypes.NATURAL);

    private ElementalDamageIndicator() {
    }

    /** Lo que no es de ningun elemento: el numero, sin simbolo. */
    public static void showPlain(LivingEntity target, float amount) {
        if (amount > 0.0F) {
            send(target, KINDS.size(), amount, false);
        }
    }

    /** Cartel del golpe critico fisico (punto debil). */
    public static void showCritical(LivingEntity target, float amount) {
        send(target, KINDS.size() + 1, amount, true);
    }

    public static void show(LivingEntity target, ResourceKey<DamageType> element, float amount) {
        if (amount > 0.0F) {
            int kind = KINDS.indexOf(element);
            send(target, kind < 0 ? KINDS.size() : kind, amount, WeakPointManager.isCriticalNow(target));
        }
    }

    private static void send(LivingEntity target, int kind, float amount, boolean critical) {
        if (!target.level().isClientSide()) {
            Networking.sendToTrackingAndSelf(target, new DamagePopPacket(target.getId(), kind, amount, critical));
        }
    }
}
