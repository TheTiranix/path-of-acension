// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.WeaponWeights;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tudominio.elementaldamage.ModAttributes;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Los bonos y las contras de cada raza en los habitantes, con los mismos numeros que en los jugadores (RaceAttributeManager). El resto de las
 * pasivas (golpe elemental, armadura ignorada, caida, daño reducido) esta en KingdomEvents y RacialElemental.
 */
public final class NpcRaces {
    private NpcRaces() {
    }

    /** Los humanos del reino sin dios son Herejes. Los elfos de luz no son una raza jugable: no tienen numeros propios. */
    public static Race of(FactionNpcEntity npc) {
        return switch (npc.getPeople()) {
            case ANGEL -> Race.ANGEL;
            case DEMON -> Race.DEMONIO;
            case GIANT -> Race.STONE_GIANT;
            case HUMAN -> npc.getKingdom() == Kingdom.HEREJE ? Race.HEREJE : Race.HUMANO;
            case ELF -> Race.HUMANO;
        };
    }

    /** Se puede llamar de nuevo sin que se acumule. */
    public static void apply(FactionNpcEntity npc) {
        switch (of(npc)) {
            case HEREJE -> {
                add(npc, ModAttributes.DODGE_CHANCE.get(), 0.05, Operation.ADDITION);
                add(npc, Attributes.MOVEMENT_SPEED, 0.10, Operation.MULTIPLY_TOTAL);
            }
            case DEMONIO -> {
                add(npc, Attributes.ATTACK_DAMAGE, 0.05, Operation.MULTIPLY_TOTAL);
                add(npc, ModAttributes.RESIST_LIGHT.get(), -0.40, Operation.ADDITION);
                add(npc, ModAttributes.RESIST_FIRE.get(), 0.15, Operation.ADDITION);
            }
            case ANGEL -> add(npc, ModAttributes.RESIST_LIGHT.get(), 0.10, Operation.ADDITION);
            case STONE_GIANT -> {
                add(npc, Attributes.MAX_HEALTH, 0.20, Operation.MULTIPLY_TOTAL);
                add(npc, Attributes.MOVEMENT_SPEED, -0.10, Operation.MULTIPLY_TOTAL);
            }
            default -> {
            }
        }
    }

    /** Lo que tiene de propio cada uno (ver Talent). Tambien se puede llamar de nuevo. */
    public static void applyTalent(FactionNpcEntity npc) {
        double[] own = Talent.bonus(npc.getUUID());
        add(npc, "talent", Attributes.MAX_HEALTH, own[0], Operation.MULTIPLY_TOTAL);
        add(npc, "talent", Attributes.ATTACK_DAMAGE, own[1], Operation.MULTIPLY_TOTAL);
        add(npc, "talent", Attributes.MOVEMENT_SPEED, own[2], Operation.MULTIPLY_TOTAL);
        if (Talent.of(npc) == Talent.DURO) {
            add(npc, "talent", Attributes.KNOCKBACK_RESISTANCE, 0.35, Operation.ADDITION);
        }
    }

    /** Velocidad de golpe y de carga del arco respecto de lo normal. */
    public static double haste(FactionNpcEntity npc) {
        double race = switch (of(npc)) {
            case HEREJE -> 1.10;
            case STONE_GIANT -> 0.90;
            default -> 1.0;
        };
        // un arquero que lleva mas de 50 de peso entre las dos manos carga mas lento, como un jugador (WeaponRules)
        return race + Talent.of(npc).haste - (npc.isArcher() && WeaponWeights.totalWeight(npc) > WeaponWeights.THRESHOLD ? 0.15 : 0.0);
    }

    private static void add(FactionNpcEntity npc, Attribute attribute, double amount, Operation operation) {
        add(npc, "race", attribute, amount, operation);
    }

    private static void add(FactionNpcEntity npc, String why, Attribute attribute, double amount, Operation operation) {
        AttributeInstance instance = npc.getAttribute(attribute);
        UUID id = UUID.nameUUIDFromBytes(("tcorigenes:npc_" + why + ":" + attribute.getDescriptionId()).getBytes(StandardCharsets.UTF_8));
        if (instance != null && instance.getModifier(id) == null) {
            instance.addPermanentModifier(new AttributeModifier(id, "npc_" + why, amount, operation));
        }
    }
}
