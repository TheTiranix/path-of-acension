// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.weapon;

import com.tudominio.elementaldamage.ModDamageTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Bonus de set completo (pedido de alejandr0): con las 4 piezas puestas cada golpe suma daño elemental FIJO: Valkyrie +3 de luz y +3 natural,
 * Phoenix +3 de fuego y +3 lunar, Neptune +6 de agua, arcane +5 de luz y black steel +5 lunar; estos dos, ademas, un 20% mas de todo el daño de ese elemento. El golpe elemental sale aparte, igual que el de las armas (ver WeaponElemental).
 */
public final class ArmorSetBonus {
    /** amount: lo que suma cada golpe; boost: cuanto mas hace todo el daño de ese elemento. */
    public record SetBonus(String prefix, ResourceKey<DamageType> element, double amount, double boost, boolean inWaterOnly) {
        public SetBonus(String prefix, ResourceKey<DamageType> element, double amount) {
            this(prefix, element, amount, 0.0, false);
        }
    }

    /** Daño elemental fijo por golpe con el set completo (ver arriba). */
    public static final List<SetBonus> SETS = List.of(
            new SetBonus("aether:neptune_", ModDamageTypes.WATER_ELEMENTAL, 6.0),
            new SetBonus("aether:phoenix_", ModDamageTypes.FIRE_ELEMENTAL, 3.0),
            new SetBonus("aether:phoenix_", ModDamageTypes.LUNAR, 3.0),
            new SetBonus("aether:valkyrie_", ModDamageTypes.LIGHT, 3.0),
            new SetBonus("aether:valkyrie_", ModDamageTypes.NATURAL, 3.0),
            // Depth (Sea Dwellers): +2 de agua solo dentro del agua
            new SetBonus("seadwellers:depth_", ModDamageTypes.WATER_ELEMENTAL, 2.0, 0.0, true),
            new SetBonus("testamentodelacarne:arcane_", ModDamageTypes.LIGHT, 5.0, 0.20, false),
            new SetBonus("testamentodelacarne:black_steel_", ModDamageTypes.LUNAR, 5.0, 0.20, false));

    /** Armaduras divinas (Celestisynth): +2.5% de daño elemental por pieza. */
    public static final double PIECE_BONUS = 0.025;
    public static final Map<String, ResourceKey<DamageType>> PIECE_SETS = Map.of(
            "celestisynth:solar_crystal_", ModDamageTypes.FIRE_ELEMENTAL,
            "celestisynth:lunar_stone_", ModDamageTypes.LUNAR,
            "testamentodelacarne:divine_winter_", ModDamageTypes.ICE,
            "testamentodelacarne:divine_primal_", ModDamageTypes.NATURAL);

    private ArmorSetBonus() {
    }

    private static boolean hasFullSet(Player player, String prefix) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(player.getItemBySlot(slot).getItem());
            if (id == null || !id.toString().startsWith(prefix)) {
                return false;
            }
        }
        return true;
    }

    /** Golpes elementales que suma el set completo que lleva puesto el jugador a cada golpe (vacio si no lleva ninguno). */
    public static List<WeaponBalance.Extra> extras(Player player) {
        List<WeaponBalance.Extra> extras = new ArrayList<>();
        for (SetBonus bonus : SETS) {
            if (hasFullSet(player, bonus.prefix()) && (!bonus.inWaterOnly() || player.isInWater() || player.isUnderWater())) {
                extras.add(new WeaponBalance.Extra(bonus.element(), (float) bonus.amount()));
            }
        }
        return extras;
    }

    /** 1.0 sin bonus; mas 2.5% por pieza divina (Solar Crystal / Lunar Stone) y lo que amplifique el set completo. */
    public static double multiplier(Player player, ResourceKey<DamageType> element) {
        double result = 1.0;
        for (SetBonus bonus : SETS) {
            if (bonus.boost() > 0.0 && bonus.element().equals(element) && hasFullSet(player, bonus.prefix())) {
                result += bonus.boost();
            }
        }
        for (var entry : PIECE_SETS.entrySet()) {
            if (entry.getValue().equals(element)) {
                int pieces = 0;
                for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(player.getItemBySlot(slot).getItem());
                    if (id != null && id.toString().startsWith(entry.getKey())) {
                        pieces++;
                    }
                }
                result += PIECE_BONUS * pieces;
            }
        }
        return result;
    }
}
