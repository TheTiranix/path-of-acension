// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.favor;

import java.util.List;
import com.tudominio.elementaldamage.ModDamageTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import org.jetbrains.annotations.Nullable;

/**
 * El panteon segun el lore final:
 * - Pater: creador tirano y perfeccionista; destierra al inframundo a Deiros, el angel rebelde
 *   de los 7 pecados capitales.
 * - Meidris: compasiva (naturaleza, vida, magia blanca); de ella nace Filis.
 * - Filis: redencion y curacion, hija de Meidris.
 * - Luna: hija agenero de Deiros; sirve a Pater controlando la magia oscura y las criaturas de la noche.
 * - Deiros: rebeldia y fuego, desterrado.
 * De donde sale el favor de cada uno: ver FavorEvents y AltarBlock.
 * main y second: los elementos en los que se transforma su daño (ver RacialElemental#applyGod).
 */
public enum Deity {
    PATER("Pater", ModDamageTypes.LIGHT, ModDamageTypes.ELECTRIC),
    MEIDRIS("Meidris", ModDamageTypes.NATURAL, ModDamageTypes.LIGHT),
    LUNA("Luna", ModDamageTypes.LUNAR, ModDamageTypes.EARTH),
    FILIS("Filis", ModDamageTypes.WATER_ELEMENTAL, ModDamageTypes.AIR),
    DEIROS("Deiros", ModDamageTypes.FIRE_ELEMENTAL, ModDamageTypes.LUNAR),
    /** No se lo nombra en ningun lado (pedido de alejandr0): queda por los mundos ya empezados, que guardan su lugar en la lista. */
    TEMPO("Tthempo", null, null),
    NYTHROS("Nythros", ModDamageTypes.ENDER_ELEMENTAL, ModDamageTypes.ICE);

    /** Los que existen para el jugador. */
    public static final List<Deity> KNOWN = List.of(PATER, MEIDRIS, LUNA, FILIS, DEIROS, NYTHROS);

    private final String displayName;
    @Nullable
    public final ResourceKey<DamageType> main;
    @Nullable
    public final ResourceKey<DamageType> second;

    Deity(String displayName, @Nullable ResourceKey<DamageType> main, @Nullable ResourceKey<DamageType> second) {
        this.displayName = displayName;
        this.main = main;
        this.second = second;
    }

    public String getDisplayName() {
        return displayName;
    }
}
