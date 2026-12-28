// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tudominio.elementaldamage.ModDamageTypes;
import com.tudominio.elementaldamage.PendingElementalHits;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/**
 * Los hechizos de Iron's Spellbooks entran en el sistema de daño elemental (diseño de la magia): cada escuela de magia pega con el elemento
 * del pack (fuego, hielo, rayo = electrico, sagrado = luz, ender, naturaleza). Sangre, eldritch y evocacion no tienen elemento y quedan como estan.
 * Reglas, iguales que para las armas: con el Prisma Convertidor todo el golpe pasa a su elemento; si la raza tiene un elemento propio solo
 * se convierten los hechizos de ese elemento (los demas pegan como daño magico normal, sin elemental: no se anulan para no dejar inutil al mago).
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class SpellElemental {
    private static final Map<String, ResourceKey<DamageType>> SCHOOLS = Map.of(
            "fire_magic", ModDamageTypes.FIRE_ELEMENTAL,
            "ice_magic", ModDamageTypes.ICE,
            "lightning_magic", ModDamageTypes.ELECTRIC,
            "holy_magic", ModDamageTypes.LIGHT,
            "ender_magic", ModDamageTypes.ENDER_ELEMENTAL,
            "nature_magic", ModDamageTypes.NATURAL);

    /** true mientras entra como elemental el golpe de un hechizo: las reglas de la magia le siguen valiendo (GeneralDamageRules). */
    public static boolean converting;

    private SpellElemental() {
    }

    /** El elemento en que se convierte un hechizo de esa escuela lanzado por ese jugador, o null si pega como magia comun. */
    @Nullable
    public static ResourceKey<DamageType> elementOf(Player caster, ResourceLocation damageType) {
        ResourceKey<DamageType> element = damageType.getNamespace().equals("irons_spellbooks") ? SCHOOLS.get(damageType.getPath()) : null;
        if (element == null) {
            return null;
        }
        ResourceKey<DamageType> converted = ElementalRestriction.converterElement(caster), race = ElementalRestriction.raceElement(caster);
        return converted != null ? converted : race != null && !race.equals(element) ? null : element;
    }

    @Nullable
    public static ResourceKey<DamageType> elementOf(LivingHurtEvent event) {
        return event.getSource().getEntity() instanceof Player caster && !caster.level().isClientSide() && event.getAmount() > 0.0F
                ? event.getSource().typeHolder().unwrapKey().map(key -> elementOf(caster, key.location())).orElse(null) : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        ResourceKey<DamageType> element = elementOf(event);
        if (element == null) {
            return;
        }
        event.setCanceled(true); // el golpe entero pasa a ser el elemental, no se suma aparte
        converting = true;
        try {
            PendingElementalHits.hurtNow(event.getEntity(), (Player) event.getSource().getEntity(), element, event.getAmount());
        } finally {
            converting = false;
        }
    }
}
