// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import net.minecraft.world.level.Level;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.tcorigenes.tcorigenes.TCOrigenes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Que tan adelantado esta un reino segun la distancia al spawn. De aca sale el equipo de los guardias (GuardGear), el material de las ballestas y el botin
 * de los cofres (gen_kingdom_loot.py): en un cofre nunca hay algo mejor que lo que lleva puesto el guardia mejor equipado del lugar.
 */
public final class Riches {
    /** 0 = hierro, 1 y 2 = diamante y parecidos, 3 = lo mejor: black steel, arcane, fiery, wintry, netherite y gravitite, que en este pack valen lo mismo. */
    public static final int TOP = 3;
    /** Las ciudades del End, esten donde esten: siempre lo mejor, y encantado. */
    public static final int END = 4;
    /** A cuantos bloques del spawn empieza cada escalon. */
    private static final int[] FROM = {2500, 7500, 15000};

    private Riches() {
    }

    public static int at(ServerLevel level, double x, double z) {
        return level.dimension() == Level.END ? END : byDistance(level, x, z);
    }

    /** Lo que esta construido (ballestas, librerias) sale de aca tambien en el End: si no, los albañiles verian distintas las ciudades que ya estan hechas. */
    static int byDistance(ServerLevel level, double x, double z) {
        BlockPos spawn = level.getSharedSpawnPos();
        double far = Math.hypot(x - spawn.getX(), z - spawn.getZ());
        int step = 0;
        while (step < TOP && far >= FROM[step]) {
            step++;
        }
        return step;
    }

    /** Condicion de una tabla de botin: el cofre esta en un reino de ese escalon. */
    public record Check(int min, int max) implements LootItemCondition {
        private static final LootItemConditionType TYPE = new LootItemConditionType(new Serializer<Check>() {
            @Override
            public void serialize(JsonObject json, Check check, JsonSerializationContext context) {
                json.addProperty("min", check.min);
                json.addProperty("max", check.max);
            }

            @Override
            public Check deserialize(JsonObject json, JsonDeserializationContext context) {
                return new Check(GsonHelper.getAsInt(json, "min", 0), GsonHelper.getAsInt(json, "max", END));
            }
        });

        @Override
        public LootItemConditionType getType() {
            return TYPE;
        }

        @Override
        public boolean test(LootContext context) {
            Vec3 at = context.getParamOrNull(LootContextParams.ORIGIN);
            int step = at == null ? 0 : at(context.getLevel(), at.x, at.z);
            return step >= min && step <= max;
        }
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterEvent event) -> event.register(Registries.LOOT_CONDITION_TYPE,
                helper -> helper.register(ResourceLocation.fromNamespaceAndPath(TCOrigenes.MOD_ID, "riches"), Check.TYPE)));
    }
}
