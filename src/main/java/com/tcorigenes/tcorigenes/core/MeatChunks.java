// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import com.tcorigenes.tcorigenes.item.MeatChunkItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los animales que no tienen un cuerpo propio en Butcher's Delight dejan trozos enteros de su carne, mas cuantos mas grandes son. Se cuelgan del gancho y se filetean: ahi sueltan
 * carne y lo que el animal soltaba de por si (block.HookedMeatBlock). Un solo objeto para todos: el nombre y lo que da salen del animal que lleva anotado.
 */
public final class MeatChunks {
    /** Hasta que volumen (bloques cubicos) llega cada tamaño: diminuto, pequeño, mediano y grande; lo que pasa, gigante. */
    private static final float[] SIZES = {0.12F, 0.7F, 3.2F, 14.0F};
    private static final int MOST = 16;
    private static final int[] MEAT = {1, 2, 3, 5, 8};
    /** Los que nunca: los que ya tienen su cuerpo, los dragones, los jefes y los que no son de carne. Y los que si aunque no sean animales para el juego. */
    private static final TagKey<EntityType<?>> NEVER = tag("no_meat_chunk"), ALSO = tag("meat_chunk");

    private MeatChunks() {
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(ForgeRegistries.ENTITY_TYPES.getRegistryKey(), ResourceLocation.fromNamespaceAndPath("tcorigenes", name));
    }

    public static boolean leaves(Entity entity) {
        if (!(entity instanceof LivingEntity animal) || animal.isBaby() || animal.getType().is(NEVER) || !ModList.get().isLoaded("butchersdelight")) {
            return false;
        }
        if (animal instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return false;
        }
        boolean flesh = animal.getMobType() != MobType.UNDEAD && animal.getMobType() != MobType.ARTHROPOD;
        return animal.getType().is(ALSO) || flesh && (animal instanceof Animal || animal instanceof WaterAnimal && !(animal instanceof AbstractFish));
    }

    private static float bulk(EntityType<?> type) {
        return type.getWidth() * type.getWidth() * type.getHeight();
    }

    /** De 0 (diminuto) a 4 (gigante). */
    public static int size(EntityType<?> type) {
        int size = 0;
        while (size < SIZES.length && bulk(type) >= SIZES[size]) {
            size++;
        }
        return size;
    }

    public static int count(EntityType<?> type) {
        return Mth.clamp(Math.round(1.5F * (float) Math.pow(bulk(type), 0.45)), 1, MOST);
    }

    public static ItemStack chunks(EntityType<?> type) {
        return MeatChunkItem.of(type, count(type));
    }

    /** Lo que da un trozo: la carne del animal, sus huesos y su parte de lo que soltaba de por si. */
    public static List<ItemStack> fillet(ServerLevel level, Player player, BlockPos pos, EntityType<?> type) {
        List<ItemStack> given = new ArrayList<>();
        RandomSource random = level.random;
        int size = size(type), pieces = count(type);
        ItemStack meat = new ItemStack(size == 0 ? Items.RABBIT : Items.BEEF);
        if (type.create(level) instanceof LivingEntity animal) {
            animal.moveTo(Vec3.atCenterOf(pos));
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, animal).withParameter(LootContextParams.ORIGIN, animal.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player)).withParameter(LootContextParams.KILLER_ENTITY, player)
                    .withParameter(LootContextParams.DIRECT_KILLER_ENTITY, player).withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck())
                    .create(LootContextParamSets.ENTITY);
            boolean found = false;
            for (ItemStack stack : level.getServer().getLootData().getLootTable(animal.getLootTable()).getRandomItems(params)) {
                if (!stack.isEdible()) { // lo que no es carne se reparte entre todos los trozos del animal
                    stack.setCount(stack.getCount() / pieces + (random.nextInt(pieces) < stack.getCount() % pieces ? 1 : 0));
                } else if (!found) {
                    found = true;
                    meat = stack.copyWithCount(1);
                }
                given.add(stack);
            }
        }
        given.add(meat.copyWithCount(MEAT[size]));
        if (size > 0) {
            given.add(new ItemStack(Items.BONE, 1 + random.nextInt(size + 1)));
        }
        given.removeIf(ItemStack::isEmpty);
        return given;
    }
}
