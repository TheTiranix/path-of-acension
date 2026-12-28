// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** En que anda montada la gente de cada reino: animales que tambien puede domar o montar un jugador. Si falta el mod, van a caballo. */
public final class Mounts {
    private static final String SADDLE = "Tame:1b,SaddleItem:{id:\"minecraft:saddle\",Count:1b}";

    private Mounts() {
    }

    /** Variant: color (0 blanco, 1 crema, 2 alazan, 3 marron, 4 negro, 5 gris) + 256 * manchas. */
    private static String horse(int variant, String armor) {
        return "{id:\"minecraft:horse\",Variant:" + variant + "," + SADDLE + (armor == null ? "" : ",ArmorItem:{id:\"minecraft:" + armor + "_horse_armor\",Count:1b}") + "}";
    }

    private static List<String> of(Kingdom kingdom, boolean guard) {
        return switch (kingdom) {
            case PATER_1 -> guard ? List.of(horse(5, "iron"), horse(3, "iron"), horse(0, "golden")) : List.of(horse(2, null), horse(259, null));
            case PATER_2 -> List.of("{id:\"aether:moa\",MoaType:\"aether:white\",Saddled:1b,PlayerGrown:1b,AmountFed:3}",
                    "{id:\"aether:moa\",MoaType:\"aether:blue\",Saddled:1b,PlayerGrown:1b,AmountFed:3}");
            case FILIS -> List.of(horse(0, guard ? "leather" : null), horse(1, null), horse(513, null));
            case DEIROS_1 -> List.of("{id:\"minecraft:camel\"," + SADDLE + "}");
            case DEIROS_2 -> List.of("{id:\"minecraft:skeleton_horse\"," + SADDLE + "}");
            case LUNA -> List.of(horse(4, guard ? "diamond" : null), horse(4, null), horse(260, null));
            case MEIDRIS_1 -> List.of("{id:\"alexsmobs:grizzly_bear\"}", horse(3, null), horse(1027, null));
            case MEIDRIS_2 -> List.of("{id:\"iceandfire:hippogryph\",Variant:0,Saddled:1b}", "{id:\"iceandfire:hippogryph\",Variant:2,Saddled:1b}");
            case HEREJE -> List.of("{id:\"alexsmobs:tusklin\",Saddle:1b,PassiveTicks:24000}", horse(261, guard ? "iron" : null));
            case NYTHROS_1 -> List.of(horse(4, guard ? "iron" : null), horse(5, null));
            case NYTHROS_2 -> List.of("{id:\"minecraft:skeleton_horse\"," + SADDLE + "}");
            case TEMPO -> List.of(horse(5, null));
        };
    }

    /** Un animal ya ensillado y sin colocar en el mundo; null si no se pudo crear. */
    @Nullable
    public static Mob create(Level level, Kingdom kingdom, boolean guard, RandomSource random) {
        List<String> options = of(kingdom, guard);
        try {
            CompoundTag tag = TagParser.parseTag(options.get(random.nextInt(options.size())));
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(new ResourceLocation(tag.getString("id")))) {
                tag = TagParser.parseTag(horse(3, null));
            }
            tag.putBoolean("PersistenceRequired", true);
            Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
            if (entity instanceof Camel camel) {
                camel.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.22); // con un jinete que no es jugador no galopa: iria a paso de hombre
            }
            return entity instanceof Mob mob ? mob : null;
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
