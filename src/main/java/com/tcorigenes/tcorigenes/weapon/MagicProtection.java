// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tudominio.elementaldamage.ModAttributes;
import com.tudominio.elementaldamage.ModDamageTypes;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/**
 * La armadura protege de toda la magia igual que del daño normal (pedido de alejandr0), aunque en el juego base la atraviese; menos de la que se hizo a proposito para atravesarla. Y dos
 * protecciones mas, con la misma cuenta de ArmorFormula, que bajan lo que la armadura dejo pasar: la magica, de la magia y los elementos, y la fisica, de todo lo demas que la armadura frena.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class MagicProtection {
    /** Magia de otros mods que no lo dice ni en su nombre ni en una etiqueta. */
    private static final Set<String> SPELLS = Set.of("minecraft:dragon_breath", "minecraft:sonic_boom", "twilightforest:lich_bolt", "twilightforest:lich_bomb", "twilightforest:lifedrain",
            "twilightforest:twilight_scepter");
    private static final TagKey<DamageType> IS_MAGIC = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "is_magic"));
    private static final Set<String> SCHOOLS = Set.of("irons_spellbooks", "ars_nouveau", "ars_elemental");

    private MagicProtection() {
    }

    private static boolean isMagic(DamageSource source, ResourceKey<DamageType> type) {
        String path = type.location().getPath();
        return ModDamageTypes.ALL.contains(type) || SPELLS.contains(type.location().toString()) || SCHOOLS.contains(type.location().getNamespace())
                || source.is(IS_MAGIC) || path.contains("magic") || path.contains("spell");
    }

    /** La que tiene que entrar entera: la que tampoco frena la resistencia, y los atributos de Apotheosis que suman daño perforante. */
    private static boolean isPiercing(DamageSource source, ResourceKey<DamageType> type) {
        String mod = type.location().getNamespace();
        return source.is(DamageTypeTags.BYPASSES_RESISTANCE) || source.is(DamageTypeTags.BYPASSES_ARMOR) && (mod.equals("attributeslib") || mod.equals("apotheosis"));
    }

    private static float value(LivingEntity entity, Attribute attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance == null ? 0.0F : (float) instance.getValue();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        ResourceKey<DamageType> type = source.typeHolder().unwrapKey().orElse(null);
        if (event.getAmount() <= 0.0F || type == null) {
            return;
        }
        LivingEntity entity = event.getEntity();
        boolean ignoresArmor = source.is(DamageTypeTags.BYPASSES_ARMOR);
        if (!isMagic(source, type)) {
            if (!ignoresArmor) {
                event.setAmount(event.getAmount() * ArmorFormula.taken(value(entity, ModAttributes.PHYSICAL_PROTECTION.get())));
            }
        } else if (!isPiercing(source, type)) {
            float left = ignoresArmor ? CombatRules.getDamageAfterAbsorb(event.getAmount(), value(entity, Attributes.ARMOR), value(entity, Attributes.ARMOR_TOUGHNESS)) : event.getAmount();
            event.setAmount(left * ArmorFormula.taken(value(entity, ModAttributes.MAGIC_PROTECTION.get())));
        }
    }
}
