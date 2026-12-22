// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.tcorigenes.tcorigenes.TCOrigenes;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;

/** Los reinos: de que dios son, que razas viven ahi (pesos en el orden de People) y a quien no soportan. */
public enum Kingdom {
    PATER_1(Faction.PATER, Side.CREATOR, () -> Items.IRON_SWORD, 60, 22, 10, 0, 8),
    PATER_2(Faction.PATER, Side.CREATOR, () -> Items.GOLDEN_SWORD, 30, 70, 0, 0, 0),
    FILIS(Faction.FILIS, Side.NONE, () -> Items.IRON_SWORD, 60, 12, 18, 0, 10),
    DEIROS_1(Faction.DEIROS, Side.REBEL, () -> Items.STONE_SWORD, 70, 0, 0, 18, 12),
    DEIROS_2(Faction.DEIROS, Side.REBEL, () -> Items.NETHERITE_SWORD, 25, 0, 0, 65, 10),
    LUNA(Faction.LUNA, Side.REBEL, () -> Items.IRON_SWORD, 70, 0, 0, 18, 12),
    MEIDRIS_1(Faction.MEIDRIS, Side.NONE, () -> Items.IRON_SWORD, 58, 10, 20, 0, 12),
    MEIDRIS_2(Faction.MEIDRIS, Side.NONE, () -> Items.IRON_SWORD, 18, 6, 70, 0, 6),
    /** Sin dios: sus guardias atacan a la gente de cualquier otro reino. */
    HEREJE(null, Side.HERETIC, () -> Items.IRON_AXE, 60, 10, 10, 10, 10),
    /** La gente de Tempo anda suelta: todavia no tiene ciudad. */
    TEMPO(Faction.TEMPO, Side.NONE, () -> Items.IRON_SWORD, 100, 0, 0, 0, 0);

    /** Razas de los habitantes; la letra es la de sus texturas (ver tools/npc_models). */
    public enum People {
        HUMAN('h'), ANGEL('a'), ELF('e'), DEMON('d'), GIANT('g');

        public final char letter;

        People(char letter) {
            this.letter = letter;
        }
    }

    private enum Side {
        /** Mata demonios y criaturas oscuras. */
        CREATOR,
        /** Mata angeles y elfos de luz. */
        REBEL, HERETIC, NONE
    }

    private static final TagKey<EntityType<?>> CREATOR_FOES = foes("creator_foes");
    private static final TagKey<EntityType<?>> REBEL_FOES = foes("rebel_foes");

    /** null en el Hereje. */
    public final Faction faction;
    public final Supplier<Item> weapon;
    private final Side side;
    private final int[] weights;
    private final TagKey<Biome> biomes;

    Kingdom(Faction faction, Side side, Supplier<Item> weapon, int... weights) {
        this.faction = faction;
        this.side = side;
        this.weapon = weapon;
        this.weights = weights;
        this.biomes = TagKey.create(Registries.BIOME, id("has_structure/kingdom_" + id()));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, path);
    }

    private static TagKey<EntityType<?>> foes(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, id(path));
    }

    /** El mismo nombre que usan los planos (Cities), las estructuras y las texturas. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public net.minecraft.network.chat.Component getDisplayName() {
        return net.minecraft.network.chat.Component.translatable("pa.kingdom." + id());
    }

    public static Kingdom byId(String id) {
        for (Kingdom kingdom : values()) {
            if (kingdom.id().equals(id)) {
                return kingdom;
            }
        }
        return null;
    }

    public static Kingdom byOrdinalSafe(int ordinal) {
        return ordinal < 0 || ordinal >= values().length ? PATER_1 : values()[ordinal];
    }

    /** Reino de un NPC que nace suelto: el que tiene ciudades en ese bioma o, si no hay, el de la faccion del bioma. */
    public static Kingdom fromBiome(Holder<Biome> biome) {
        for (Kingdom kingdom : values()) {
            if (biome.is(kingdom.biomes)) {
                return kingdom;
            }
        }
        return biome.unwrapKey().map(Faction::fromBiome).map(Kingdom::of).orElse(PATER_1);
    }

    /** Reino al que pertenece la gente suelta de una faccion. */
    public static Kingdom of(Faction faction) {
        return switch (faction) {
            case PATER -> PATER_1;
            case FILIS -> FILIS;
            case MEIDRIS -> MEIDRIS_1;
            case LUNA -> LUNA;
            case DEIROS -> DEIROS_2;
            case TEMPO -> TEMPO;
        };
    }

    public People randomPeople(RandomSource random) {
        int total = 0;
        for (int weight : weights) {
            total += weight;
        }
        int roll = random.nextInt(total);
        for (People people : People.values()) {
            roll -= weights[people.ordinal()];
            if (roll < 0) {
                return people;
            }
        }
        return People.HUMAN;
    }

    // ------------------------------------------------------------------ enemistades (solo las aplican los guardias)

    public boolean hates(Kingdom other, People people) {
        return other != this && switch (side) {
            case CREATOR -> people == People.DEMON;
            case REBEL -> people == People.ANGEL || people == People.ELF;
            case HERETIC -> true;
            case NONE -> false;
        };
    }

    /** Un jugador de raza enemiga se salva si tiene favor con algun dios de este bando. */
    public boolean hates(ServerPlayer player) {
        return switch (side) {
            case CREATOR -> FavorManager.getFavorRace(player) == Race.DEMONIO && !FavorManager.isLiked(player, FavorManager.CREATOR_PANTHEON);
            case REBEL -> FavorManager.getFavorRace(player) == Race.ANGEL && !FavorManager.isLiked(player, FavorManager.REBEL_CAMP);
            case HERETIC, NONE -> false;
        };
    }

    public boolean hates(EntityType<?> type) {
        return side == Side.CREATOR && type.is(CREATOR_FOES) || side == Side.REBEL && type.is(REBEL_FOES);
    }
}
