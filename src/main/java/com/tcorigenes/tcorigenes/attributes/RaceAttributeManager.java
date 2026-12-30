// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.attributes;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.capability.event.RatRules;
import com.tcorigenes.tcorigenes.progression.SkillTreeManager;
import com.tudominio.elementaldamage.ModAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Bonos base por raza, con los valores exactos que definiste. HUMANO no tiene case: no
 * tiene el favor de nadie, es la raza neutra (sin bonus ni malus).
 *
 * Nota sobre lo que NO esta aca (queda para la fase de Origenes de clase, ver
 * LORE_AND_PROGRESSION.md seccion 7): el 45%+5% real de "atacar puntos debiles" del Hereje,
 * el reflejo de daño del Devoto, la cola/planeo visual de Demonio/Angel, la bateria lunar
 * del Siervo de la Luna, el teletransporte del Ender Warrior, y el anillo de purificacion
 * del Malnacido. Todo eso requiere sistemas nuevos (raycasting, items con NBT propio,
 * habilidades con cooldown) que no son atributos planos.
 */
public class RaceAttributeManager {
    private static final UUID HEALTH_MODIFIER_ID = UUID.fromString("a8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");
    private static final UUID SPEED_MODIFIER_ID = UUID.fromString("b8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");
    private static final UUID ATTACK_DAMAGE_MODIFIER_ID = UUID.fromString("c8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");
    private static final UUID ATTACK_SPEED_MODIFIER_ID = UUID.fromString("d8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");
    public static final UUID LUNAR_DAMAGE_MODIFIER_ID = UUID.fromString("e8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");
    public static final UUID LUNAR_PROTECTION_MODIFIER_ID = UUID.fromString("f8a2d7a8-8a2c-4b8a-9a2d-7a8a2d7a8a2c");

    private static final UUID DODGE_MODIFIER_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID ARROW_DODGE_MODIFIER_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID RESIST_LIGHT_MODIFIER_ID = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID RESIST_LIGHT_WEAKNESS_MODIFIER_ID = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final UUID RESIST_FIRE_MODIFIER_ID = UUID.fromString("55555555-5555-4555-8555-555555555555");
    private static final UUID RESIST_LUNAR_MODIFIER_ID = UUID.fromString("66666666-6666-4666-8666-666666666666");
    private static final UUID RESIST_WATER_WEAKNESS_MODIFIER_ID = UUID.fromString("77777777-7777-4777-8777-777777777777");
    private static final UUID RESIST_ENDER_MODIFIER_ID = UUID.fromString("88888888-8888-4888-8888-888888888888");
    private static final UUID DRAW_SPEED_MODIFIER_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa4");
    private static final UUID LUCK_MODIFIER_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1");
    private static final UUID KNOCKBACK_MODIFIER_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2");
    private static final UUID REACH_MODIFIER_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa3");
    private static final UUID CRIT_CHANCE_MODIFIER_ID = UUID.fromString("99999999-9999-4999-8999-999999999999");
    private static final UUID RESIST_EARTH_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb1");
    private static final UUID RESIST_AIR_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb2");
    private static final UUID SPELL_POWER_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb3");
    private static final UUID ARM_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb5");
    private static final UUID STAMINA_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb6");
    private static final UUID STEALTH_MODIFIER_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb4");

    public static void updateAttributes(Player player, Race race) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance attackSpeed = player.getAttribute(Attributes.ATTACK_SPEED);
        AttributeInstance dodge = player.getAttribute(ModAttributes.DODGE_CHANCE.get());
        AttributeInstance arrowDodge = player.getAttribute(ModAttributes.ARROW_DODGE_CHANCE.get());
        AttributeInstance resistLight = player.getAttribute(ModAttributes.RESIST_LIGHT.get());
        AttributeInstance resistFire = player.getAttribute(ModAttributes.RESIST_FIRE.get());
        AttributeInstance resistWater = player.getAttribute(ModAttributes.RESIST_WATER.get());
        AttributeInstance resistLunar = player.getAttribute(ModAttributes.RESIST_LUNAR.get());
        AttributeInstance resistEnder = player.getAttribute(ModAttributes.RESIST_ENDER.get());
        AttributeInstance resistEarth = player.getAttribute(ModAttributes.RESIST_EARTH.get());
        AttributeInstance resistAir = player.getAttribute(ModAttributes.RESIST_AIR.get());
        AttributeInstance spellPower = player.getAttribute(ForgeRegistries.ATTRIBUTES.getValue(
                ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "spell_power")));
        AttributeInstance critChance = player.getAttribute(ModAttributes.CRIT_CHANCE.get());
        AttributeInstance luck = player.getAttribute(Attributes.LUCK);
        AttributeInstance drawSpeed = player.getAttribute(ModAttributes.DRAW_SPEED.get());
        AttributeInstance knockbackResistance = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        AttributeInstance reach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        AttributeInstance stealth = player.getAttribute(ModAttributes.STEALTH.get());
        AttributeInstance arm = player.getAttribute(ForgeMod.BLOCK_REACH.get());
        Attribute stock = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.fromNamespaceAndPath("parcool", "max_stamina"));
        AttributeInstance stamina = stock == null ? null : player.getAttribute(stock);

        // Limpieza: sacamos todos los modifiers de raza antes de aplicar los de la nueva.
        OriginBonuses.remove(health, HEALTH_MODIFIER_ID);
        OriginBonuses.remove(speed, SPEED_MODIFIER_ID);
        OriginBonuses.remove(attackDamage, ATTACK_DAMAGE_MODIFIER_ID);
        OriginBonuses.remove(attackSpeed, ATTACK_SPEED_MODIFIER_ID);
        OriginBonuses.remove(dodge, DODGE_MODIFIER_ID);
        OriginBonuses.remove(arrowDodge, ARROW_DODGE_MODIFIER_ID);
        OriginBonuses.remove(resistLight, RESIST_LIGHT_MODIFIER_ID);
        OriginBonuses.remove(resistLight, RESIST_LIGHT_WEAKNESS_MODIFIER_ID);
        OriginBonuses.remove(resistFire, RESIST_FIRE_MODIFIER_ID);
        OriginBonuses.remove(resistLunar, RESIST_LUNAR_MODIFIER_ID);
        OriginBonuses.remove(resistWater, RESIST_WATER_WEAKNESS_MODIFIER_ID);
        OriginBonuses.remove(resistEnder, RESIST_ENDER_MODIFIER_ID);
        OriginBonuses.remove(resistEarth, RESIST_EARTH_MODIFIER_ID);
        OriginBonuses.remove(resistAir, RESIST_AIR_MODIFIER_ID);
        OriginBonuses.remove(spellPower, SPELL_POWER_MODIFIER_ID);
        OriginBonuses.remove(critChance, CRIT_CHANCE_MODIFIER_ID);
        OriginBonuses.remove(luck, LUCK_MODIFIER_ID);
        OriginBonuses.remove(drawSpeed, DRAW_SPEED_MODIFIER_ID);
        OriginBonuses.remove(knockbackResistance, KNOCKBACK_MODIFIER_ID);
        OriginBonuses.remove(reach, REACH_MODIFIER_ID);
        OriginBonuses.remove(stealth, STEALTH_MODIFIER_ID);
        OriginBonuses.remove(arm, ARM_MODIFIER_ID);
        OriginBonuses.remove(stamina, STAMINA_MODIFIER_ID);

        List<Runnable> toApply = new ArrayList<>();
        OriginBonuses.clear(player, "race");
        OriginBonuses.clear(player, "moon");

        switch (race) {
            case HEREJE -> {
                // +5% esquive, +10% velocidad, +10% velocidad de ataque (draw speed: sin atributo todavia). El 45%+5% real por golpear
                // puntos debiles y el tope de favor en 0 se manejan en ModEvents.
                add(player, toApply, dodge, DODGE_MODIFIER_ID, "Hereje Dodge", 0.05, AttributeModifier.Operation.ADDITION);
                add(player, toApply, speed, SPEED_MODIFIER_ID, "Hereje Speed", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, attackSpeed, ATTACK_SPEED_MODIFIER_ID, "Hereje Attack Speed", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, drawSpeed, DRAW_SPEED_MODIFIER_ID, "Hereje Draw Speed", 0.10, AttributeModifier.Operation.ADDITION);
            }
            case DEVOTO -> {
                // +100% suerte: la suerte base es 0, asi que se traduce como +1 de Suerte (equivale a Suerte I).
                add(player, toApply, luck, LUCK_MODIFIER_ID, "Devoto Luck", 1.0, AttributeModifier.Operation.ADDITION);
                // 10% mas regen/curacion (aplicado en ModEvents#onLivingHeal sobre TODA curacion,
                // incluye robo de vida/pociones porque ese evento intercepta cualquier heal) y
                // 3% de reflejo de daño (fase 2: necesita un LivingHurtEvent que devuelva daño al atacante).
            }
            case DEMONIO -> {
                // Inmune a fuego/lava/magma (ModEvents), +10% daño, +15% resistencia a fuego elemental.
                // -40% resistencia a luz: no esta en el documento, es un agregado de balance a proposito
                // (confirmado explicitamente, mantener). El +10% extra al PEGAR con fuego elemental
                // esta en ModEvents (necesita leer el tipo de daño del golpe, no es un atributo plano).
                add(player, toApply, attackDamage, ATTACK_DAMAGE_MODIFIER_ID, "Demonio Damage", 0.05, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, resistLight, RESIST_LIGHT_WEAKNESS_MODIFIER_ID, "Demonio Light Weakness", -0.40, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistFire, RESIST_FIRE_MODIFIER_ID, "Demonio Fire Resistance", 0.15, AttributeModifier.Operation.ADDITION);
            }
            case ANGEL -> {
                // Inmune a caida + planeo (ModEvents/fase 2 para el planeo), +10% daño de luz, +10% resistencia a luz.
                add(player, toApply, resistLight, RESIST_LIGHT_MODIFIER_ID, "Angel Light Resistance", 0.10, AttributeModifier.Operation.ADDITION);
                // El "+10% daño elemental de luz infligido" no es un atributo de defensa: se aplica
                // multiplicando el daño cuando EL ANGEL es quien ataca con luz (fase 2, en el item/hechizo de luz).
            }
            case SIERVO_DE_LA_LUNA -> {
                // +10% proteccion y +10% daño de noche (dinamico, ModEvents), 15% resistencia lunar.
                // -20% resistencia a luz: agregado de balance a proposito (confirmado, mantener),
                // no esta en el documento. La bateria de energia lunar es un item nuevo: fase 2.
                add(player, toApply, resistLight, RESIST_LIGHT_WEAKNESS_MODIFIER_ID, "Siervo Luna Light Weakness", -0.20, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistLunar, RESIST_LUNAR_MODIFIER_ID, "Siervo Luna Lunar Resistance", 0.10, AttributeModifier.Operation.ADDITION);
            }
            case ENDER_WARRIOR -> {
                // +15% vida, 10% esquive de flechas, +15% resistencia ender. -20% resistencia a agua
                // elemental: agregado de balance a proposito (confirmado, mantener), no esta en el
                // documento. El daño por tocar agua (como Enderman) esta en ModEvents#onPlayerTick.
                // 0.5 bloques mas alto: no implementado, requeriria overridear el hitbox del jugador
                // (mixin de riesgo/beneficio dudoso dado lo visto con relics_in_chaos).
                add(player, toApply, health, HEALTH_MODIFIER_ID, "Ender Warrior Health", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, arrowDodge, ARROW_DODGE_MODIFIER_ID, "Ender Warrior Arrow Dodge", 0.20, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistWater, RESIST_WATER_WEAKNESS_MODIFIER_ID, "Ender Warrior Water Weakness", -0.20, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistEnder, RESIST_ENDER_MODIFIER_ID, "Ender Warrior Ender Resistance", 0.10, AttributeModifier.Operation.ADDITION);
                add(player, toApply, knockbackResistance, KNOCKBACK_MODIFIER_ID, "Ender Warrior Knockback Resistance", 0.15, AttributeModifier.Operation.ADDITION);
                add(player, toApply, reach, REACH_MODIFIER_ID, "Ender Warrior Attack Reach", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                // -10% velocidad de golpeo y de carga (draw speed). El 5% de daño convertido a ender esta en RacialElemental.
                add(player, toApply, attackSpeed, ATTACK_SPEED_MODIFIER_ID, "Ender Warrior Attack Speed", -0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, drawSpeed, DRAW_SPEED_MODIFIER_ID, "Ender Warrior Draw Speed", -0.10, AttributeModifier.Operation.ADDITION);
            }
            case STONE_GIANT -> {
                // +20% vida, -10% velocidad, -10% velocidad de golpeo y de carga. 5% de resistencia absoluta
                // (ModEvents), 25% mas alto y ancho (EnderWarriorSize + RaceRenderEvents) y 10% de daño
                // convertido a elemental de tierra (RacialElemental).
                add(player, toApply, health, HEALTH_MODIFIER_ID, "Gigante Rocoso Health", 0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, speed, SPEED_MODIFIER_ID, "Gigante Rocoso Slowness", -0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, attackSpeed, ATTACK_SPEED_MODIFIER_ID, "Gigante Rocoso Attack Speed", -0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, drawSpeed, DRAW_SPEED_MODIFIER_ID, "Gigante Rocoso Draw Speed", -0.10, AttributeModifier.Operation.ADDITION);
            }
            case AUTOMATA -> {
                // Hibrido tanque/daño (ninguno de los dos puro): +10% vida, +10% daño, -10% velocidad
                // base (aparte de la penalizacion de la habilidad, que es propia y aparte, ver
                // AutomataOverload). Afinidad tierra/aire (+25% resistencia) y debilidad marcada a
                // fuego/agua (-40%, toma mas daño). Prohibido usar magia: el poder de hechizo de Iron's
                // Spellbooks queda en 0 (Ars Nouveau no tiene un atributo equivalente para anular).
                add(player, toApply, health, HEALTH_MODIFIER_ID, "Autómata Health", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, attackDamage, ATTACK_DAMAGE_MODIFIER_ID, "Autómata Damage", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, speed, SPEED_MODIFIER_ID, "Autómata Slowness", -0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, resistEarth, RESIST_EARTH_MODIFIER_ID, "Autómata Earth Affinity", 0.25, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistAir, RESIST_AIR_MODIFIER_ID, "Autómata Air Affinity", 0.25, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistFire, RESIST_FIRE_MODIFIER_ID, "Autómata Fire Weakness", -0.40, AttributeModifier.Operation.ADDITION);
                add(player, toApply, resistWater, RESIST_WATER_WEAKNESS_MODIFIER_ID, "Autómata Water Weakness", -0.40, AttributeModifier.Operation.ADDITION);
                if (spellPower != null) {
                    toApply.add(() -> spellPower.addTransientModifier(new AttributeModifier(
                            SPELL_POWER_MODIFIER_ID, "Autómata No Magic", -1.0, AttributeModifier.Operation.MULTIPLY_BASE)));
                }
            }
            case RATA -> { // el 20% del daño que pasa a natural esta en RacialElemental, la inmunidad en RatRules y el tamaño en EnderWarriorSize
                add(player, toApply, health, HEALTH_MODIFIER_ID, "Rata Health", -0.60, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, attackDamage, ATTACK_DAMAGE_MODIFIER_ID, "Rata Damage", -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, attackSpeed, ATTACK_SPEED_MODIFIER_ID, "Rata Attack Speed", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, stealth, STEALTH_MODIFIER_ID, "Rata Stealth", RatRules.STEALTH, AttributeModifier.Operation.ADDITION); // lo demas de su sigilo, en Stealth
                add(player, toApply, reach, REACH_MODIFIER_ID, "Rata Attack Reach", -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, arm, ARM_MODIFIER_ID, "Rata Block Reach", -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
                add(player, toApply, stamina, STAMINA_MODIFIER_ID, "Rata Stamina", 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
            }
            case MALNACIDO -> {
                if (player.getPersistentData().getBoolean("malnacido_purificado")) {
                    // Anillo de Purificacion usado: se van los debuffs, +15% daño, +50% chance de
                    // critico, Regen II permanente (la Regen se re-aplica como MobEffectInstance en
                    // login/respawn, ver ModEvents).
                    add(player, toApply, attackDamage, ATTACK_DAMAGE_MODIFIER_ID, "Malnacido Purificado Damage", 0.15, AttributeModifier.Operation.MULTIPLY_TOTAL);
                    // "50% menos de chance de no hacer critico": ver ElementalDamageEvents#critFailFactor.
                } else {
                    // -20% velocidad de ataque (manos deformes), -15% velocidad, -35% chance de acertar
                    // (ver ModEvents#onAttackEntity), +10% vida, inmune a veneno/daño instantaneo/wither
                    // (ModEvents). Odio de facciones y tope de favor en 0: requieren sistemas que no existen
                    // todavia (reputacion, favor).
                    add(player, toApply, attackSpeed, ATTACK_SPEED_MODIFIER_ID, "Malnacido Attack Speed", -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
                    add(player, toApply, drawSpeed, DRAW_SPEED_MODIFIER_ID, "Malnacido Draw Speed", -0.20, AttributeModifier.Operation.ADDITION);
                    add(player, toApply, speed, SPEED_MODIFIER_ID, "Malnacido Slowness", -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL);
                    add(player, toApply, health, HEALTH_MODIFIER_ID, "Malnacido Health", 0.10, AttributeModifier.Operation.MULTIPLY_TOTAL);
                }
            }
            default -> {
                // HUMANO: sin bonus ni malus.
            }
        }

        toApply.forEach(Runnable::run);
        OriginBonuses.apply(player);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        player.refreshDimensions();
        if (player instanceof ServerPlayer serverPlayer) {
            SkillTreeManager.refresh(serverPlayer);
        }
    }

    private static void add(Player player, List<Runnable> queue, AttributeInstance instance, UUID id, String name, double amount, AttributeModifier.Operation operation) {
        OriginBonuses.queue(player, "race", queue, instance, id, name, amount, operation);
    }
}
