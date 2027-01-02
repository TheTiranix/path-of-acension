// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.knowledge;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** De que es la habitacion donde esta el cofre: lo dice su tabla o lo que tiene alrededor. Sin tema, si es de algo; con tema, si ahi puede haber un libro de eso. */
public final class RoomCondition implements LootItemCondition {
    static final String LIBRARY = "biblioteca";
    /** De cada tres libros que saldrian en una biblioteca, en otra sala sale uno. */
    private static final float ROOM = 1.0F / 3.0F;
    private static final int SHELVES = 6, WIDE = 5, DOWN = 2, UP = 3;
    private static final Map<Block, String> SIGNS = Map.ofEntries(Map.entry(Blocks.ANVIL, "metalurgia"), Map.entry(Blocks.CHIPPED_ANVIL, "metalurgia"),
            Map.entry(Blocks.SMITHING_TABLE, "metalurgia"), Map.entry(Blocks.BLAST_FURNACE, "metalurgia"), Map.entry(Blocks.GRINDSTONE, "metalurgia"),
            Map.entry(Blocks.SMOKER, "carne"), Map.entry(Blocks.COMPOSTER, "botanica"), Map.entry(Blocks.STONECUTTER, "construccion"),
            Map.entry(Blocks.CARTOGRAPHY_TABLE, "viajero"), Map.entry(Blocks.FLETCHING_TABLE, "caza"), Map.entry(Blocks.ENCHANTING_TABLE, LIBRARY));

    private static final DeferredRegister<LootItemConditionType> TYPES = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, "tcorigenes");
    private static final RegistryObject<LootItemConditionType> TYPE = TYPES.register("room", () -> new LootItemConditionType(new Json()));

    /** La ultima habitacion que se miro: cada libro posible pregunta por la misma. */
    private static Vec3 seen;
    private static long seenAt;
    private static Set<String> around = Set.of();

    private final String theme;
    private final Set<String> named;

    RoomCondition(String theme, Set<String> named) {
        this.theme = theme;
        this.named = named;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE.get();
    }

    @Override
    public boolean test(LootContext context) {
        Set<String> rooms = new HashSet<>(named);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (rooms.isEmpty() && origin != null) {
            rooms.addAll(look(context.getLevel(), origin));
        }
        if (theme.isEmpty()) {
            return rooms.contains(LIBRARY) || !rooms.isEmpty() && context.getRandom().nextFloat() < ROOM;
        }
        return rooms.contains(LIBRARY) || rooms.contains(theme);
    }

    private static Set<String> look(ServerLevel level, Vec3 origin) {
        if (origin.equals(seen) && level.getGameTime() == seenAt) {
            return around;
        }
        Set<String> found = new HashSet<>();
        int shelves = 0;
        BlockPos center = BlockPos.containing(origin);
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-WIDE, -DOWN, -WIDE), center.offset(WIDE, UP, WIDE))) {
            BlockState state = level.getBlockState(at);
            shelves += state.is(Tags.Blocks.BOOKSHELVES) || state.is(Blocks.CHISELED_BOOKSHELF) ? 1 : 0;
            String sign = SIGNS.get(state.getBlock());
            if (sign != null) {
                found.add(sign);
            }
        }
        if (shelves >= SHELVES) {
            found.add(LIBRARY);
        }
        seen = origin;
        seenAt = level.getGameTime();
        around = found;
        return found;
    }

    private static final class Json implements Serializer<RoomCondition> {
        @Override
        public void serialize(JsonObject json, RoomCondition condition, JsonSerializationContext context) {
            json.addProperty("theme", condition.theme);
            json.addProperty("named", String.join(",", condition.named));
        }

        @Override
        public RoomCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            String named = GsonHelper.getAsString(json, "named", "");
            return new RoomCondition(GsonHelper.getAsString(json, "theme", ""), named.isEmpty() ? Set.of() : Set.of(named.split(",")));
        }
    }
}
