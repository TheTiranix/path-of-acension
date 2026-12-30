// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.core;

import net.minecraft.core.BlockPos;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Los bloques duros (troncos, y todo lo que pide herramienta: piedra, minerales, metal) no se rompen a mano limpia: se llega hasta la mitad, y de ahi en adelante solo lastiman. Para salir de ahi, las hojas de
 * los arboles sueltan ramas y los pastos fibra: con una rama fuerte, un pedernal y una fibra se arma el hacha improvisada.
 */
@EventBusSubscriber(modid = "tcorigenes")
public final class BareHands {
    private static final ResourceKey<DamageType> SPLINTERS = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tcorigenes", "bare_hands"));
    /** De donde sale la fibra: pastos altos, helechos y enredaderas. */
    private static final Set<String> FIBROUS = Set.of("blocks/grass", "blocks/tall_grass", "blocks/fern", "blocks/large_fern", "blocks/vine", "blocks/dead_bush");

    /** Hasta donde se puede romper con la mano. */
    private static final float HALF = 0.5F, SLOW = 0.6F;
    /** Lo que lleva cada jugador con el bloque que esta golpeando; del cliente y del servidor por separado (en el singleplayer viven juntos). */
    private static final Map<UUID, Dent> CLIENT = new HashMap<>(), SERVER = new HashMap<>();

    private static final class Dent {
        private BlockPos at = BlockPos.ZERO;
        private float done;
        private long tick;
    }

    private BareHands() {
    }

    /** true si ya llego a la mitad de ese bloque. Si lo suelta o cambia de bloque, empieza de nuevo. */
    private static boolean isHalfway(Player player, BlockPos at, BlockState state, float speed) {
        Dent dent = (player.level().isClientSide() ? CLIENT : SERVER).computeIfAbsent(player.getUUID(), id -> new Dent());
        long now = player.level().getGameTime();
        if (!dent.at.equals(at) || now - dent.tick > 5 || now < dent.tick) {
            dent.at = at.immutable();
            dent.done = 0.0F;
        }
        if (now != dent.tick) {
            dent.done += speed / Math.max(0.1F, state.getDestroySpeed(player.level(), at)) / 30.0F;
        }
        dent.tick = now;
        return dent.done >= HALF;
    }

    /** Nada que sirva para romper: ni herramienta, ni arma, ni tijera, ni lo de otros mods que sepa sacar ese bloque. */
    private static boolean isBare(ItemStack held, BlockState state) {
        return held.isEmpty() || !(held.getItem() instanceof TieredItem || held.getItem() instanceof ShearsItem || held.isDamageableItem()
                || held.isCorrectToolForDrops(state) || held.getDestroySpeed(state) > 1.0F);
    }

    private static boolean isHard(BlockState state) {
        return state.is(BlockTags.LOGS) || state.requiresCorrectToolForDrops() && state.getBlock().defaultDestroyTime() >= 1.0F && !(state.getBlock() instanceof WebBlock);
    }

    /** El juego pregunta esto en cada tick mientras se golpea un bloque, tambien en el servidor. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!isHard(event.getState()) || !isBare(player.getMainHandItem(), event.getState())) {
            return;
        }
        BlockPos at = event.getPosition().orElse(null);
        float speed = event.getNewSpeed() * SLOW;
        if (at != null && !isHalfway(player, at, event.getState(), speed)) {
            event.setNewSpeed(speed * (event.getState().requiresCorrectToolForDrops() ? 100.0F / 30.0F : 1.0F)); // sin herramienta el juego lo divide por 100 y no por 30
            return;
        }
        event.setNewSpeed(0.0F);
        if (!player.level().isClientSide() && player.tickCount % 15 == 0 && !player.isCreative()) {
            player.hurt(new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SPLINTERS)), 1.0F);
            player.displayClientMessage(Component.translatable("pa.msg.bare_hands"), true);
        }
    }

    /** Las ramas de las hojas y la fibra de los pastos. Con tijera sale el bloque, sin nada de esto. */
    @SubscribeEvent
    public static void onLoot(LootTableLoadEvent event) {
        String path = event.getName().getPath();
        if (path.startsWith("blocks/") && path.endsWith("_leaves")) {
            event.getTable().addPool(pool("weak_branch", 0.14F));
            event.getTable().addPool(pool("strong_branch", 0.06F));
        } else if (event.getName().getNamespace().equals("minecraft") && FIBROUS.contains(path)) {
            event.getTable().addPool(pool("plant_fiber", 0.18F));
        }
    }

    private static LootPool pool(String item, float chance) {
        return LootPool.lootPool().name("tcorigenes:" + item).add(LootItem.lootTableItem(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("tcorigenes", item))))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .when(InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(Tags.Items.SHEARS)))).build();
    }
}
