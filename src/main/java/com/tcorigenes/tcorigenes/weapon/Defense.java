// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.faction.NpcRaces;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tudominio.elementaldamage.ModAttributes;
import com.tudominio.elementaldamage.ModDamageTypes;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Lo que frena un golpe, en el orden que pidio alejandr0: la proteccion baja el golpe entero; la dureza, lo que entro de mas por perforarla; y el blindaje, lo que quedo, tanto mas
 * cuanto mas debil sea. Cada una tiene su version fisica y su version magica, que van despues de la comun. Vale para la magia tambien, aunque en el juego base atraviese la armadura.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class Defense {
    /** Magia de otros mods que no lo dice ni en su nombre ni en una etiqueta. */
    private static final Set<String> SPELLS = Set.of("minecraft:dragon_breath", "minecraft:sonic_boom", "twilightforest:lich_bolt", "twilightforest:lich_bomb", "twilightforest:lifedrain",
            "twilightforest:twilight_scepter");
    private static final TagKey<DamageType> IS_MAGIC = TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("forge", "is_magic"));
    private static final Set<String> SCHOOLS = Set.of("irons_spellbooks", "ars_nouveau", "ars_elemental");
    private static final ResourceLocation PIERCE = ResourceLocation.fromNamespaceAndPath("attributeslib", "armor_pierce"), SHRED = ResourceLocation.fromNamespaceAndPath("attributeslib", "armor_shred");
    /** La parte de la armadura que un demonio no mira. */
    public static final float DEMON = 0.07F;

    private Defense() {
    }

    public static boolean isMagic(DamageSource source, ResourceKey<DamageType> type) {
        String path = type.location().getPath();
        return ModDamageTypes.ALL.contains(type) || SPELLS.contains(type.location().toString()) || SCHOOLS.contains(type.location().getNamespace())
                || source.is(IS_MAGIC) || path.contains("magic") || path.contains("spell");
    }

    public static float value(LivingEntity entity, @Nullable Attribute attribute) {
        AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
        return instance == null ? 0.0F : (float) instance.getValue();
    }

    /** Lo que le queda a la proteccion despues de lo que perfora el que pega, sin importar de donde lo saque: los atributos juntan encantamientos, gemas y armas. */
    private static float left(float armor, LivingEntity attacker) {
        boolean demon = attacker instanceof Player player ? player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).map(info -> info.getRace() == Race.DEMONIO).orElse(false)
                : attacker instanceof FactionNpcEntity npc && NpcRaces.of(npc) == Race.DEMONIO;
        return Math.max(0.0F, armor * (demon ? 1.0F - DEMON : 1.0F) * (1.0F - Math.max(0.0F, value(attacker, ForgeRegistries.ATTRIBUTES.getValue(SHRED))))
                - Math.max(0.0F, value(attacker, ForgeRegistries.ATTRIBUTES.getValue(PIERCE))));
    }

    /** Lo que queda de un golpe despues de las tres defensas. */
    public static float after(LivingEntity target, DamageSource source, float damage) {
        ResourceKey<DamageType> type = source.typeHolder().unwrapKey().orElse(null);
        if (damage <= 0.0F || type == null) {
            return damage;
        }
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        boolean magic = isMagic(source, type), pierces = source.is(DamageTypeTags.BYPASSES_ARMOR);
        if (pierces && (source.is(DamageTypeTags.BYPASSES_RESISTANCE) || attacker == null && !magic)) {
            return damage; // el vacio, el hambre, una caida: no es que alguien la perfore
        }
        String mod = type.location().getNamespace();
        pierces &= !magic || mod.equals("attributeslib") || mod.equals("apotheosis"); // de la magia protege igual, menos de la que se hizo a proposito para atravesarla
        float armor = value(target, Attributes.ARMOR), own = ArmorFormula.taken(value(target, (magic ? ModAttributes.MAGIC_PROTECTION : ModAttributes.PHYSICAL_PROTECTION).get()));
        float stopped = damage * ArmorFormula.taken(armor) * own;
        float entered = pierces ? damage : attacker == null ? stopped : damage * ArmorFormula.taken(left(armor, attacker)) * own;
        float through = stopped + Math.max(0.0F, entered - stopped) * ArmorFormula.taken(value(target, Attributes.ARMOR_TOUGHNESS))
                * ArmorFormula.taken(value(target, (magic ? ModAttributes.MAGIC_TOUGHNESS : ModAttributes.PHYSICAL_TOUGHNESS).get()));
        through *= 1.0F - ArmorFormula.plated(through, value(target, ModAttributes.PLATING.get()));
        return through * (1.0F - ArmorFormula.plated(through, value(target, (magic ? ModAttributes.MAGIC_PLATING : ModAttributes.PHYSICAL_PLATING).get())));
    }

    /** Los que atraviesan la armadura no pasan por su cuenta (testamentodelacarne.mixin.ApothicArmorMixin): se hace aca. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            event.setAmount(after(event.getEntity(), event.getSource(), event.getAmount()));
        }
    }
}
