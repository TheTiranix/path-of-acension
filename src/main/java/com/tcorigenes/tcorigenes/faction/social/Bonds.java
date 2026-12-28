// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

/** Lo que mueve el vinculo de un habitante con un jugador: regalos, y desde cuando lo acompaña. La charla es Dialogue. */
public final class Bonds {
    /** Desde aca acompaña; un guardia deja su puesto recien con GUARD_FRIEND. */
    public static final int FRIEND = 40;
    public static final int GUARD_FRIEND = 60;
    /** Desde aca se hace el distraido si roba. */
    public static final int INTIMATE = 70;
    /** Con menos que esto no quiere ni hablar. */
    static final int COLD = -25;
    private static final int GIFTS_PER_DAY = 30;
    private static final int COMPANIONS = 3;

    private Bonds() {
    }

    /** Le pide que lo acompañe. Devuelve el grupo de frases de lo que contesta. */
    public static String follow(ServerPlayer player, FactionNpcEntity npc) {
        Mind mind = npc.mind();
        if (mind.bond(player) < (npc.isGuard() ? GUARD_FRIEND : FRIEND) || mind.attitude(player) < 0 || npc.isArcher()) {
            return "sigue_no";
        }
        if (companions(player) >= COMPANIONS && !mind.follows(player)) {
            return "sigue_muchos";
        }
        mind.follow(player);
        return "sigue_si";
    }

    static void react(FactionNpcEntity npc, ServerPlayer player, int amount) {
        npc.mind().addBond(player, amount);
        ((ServerLevel) npc.level()).sendParticles(amount > 0 ? npc.isBaby() ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.HEART : ParticleTypes.ANGRY_VILLAGER,
                npc.getX(), npc.getEyeY() + 0.5, npc.getZ(), Mth.clamp(Math.abs(amount) / 2, 1, 6), 0.3, 0.2, 0.3, 0.0);
        (amount > 0 ? Voices.YES : Voices.NO).from(npc);
    }

    private static int companions(ServerPlayer player) {
        int n = 0;
        for (Entity entity : player.serverLevel().getAllEntities()) {
            n += entity instanceof FactionNpcEntity npc && npc.mind().follows(player) ? 1 : 0;
        }
        return n;
    }

    // ------------------------------------------------------------------ regalos

    /** Le da lo que tiene en la mano. Devuelve el grupo de frases de lo que contesta. */
    static String gift(FactionNpcEntity npc, ServerPlayer player, Mind.Memory memory) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return "regalo_vacio";
        }
        long day = npc.level().getGameTime() / 24000;
        if (memory.giftDay != day) {
            memory.giftDay = day;
            memory.giftToday = 0;
        }
        int value = worth(held, npc);
        if (value > 0 && memory.giftToday >= GIFTS_PER_DAY) {
            return "regalo_basta";
        }
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(held.getItem()));
        memory.repeats = id.equals(memory.gift) ? memory.repeats + 1 : 0;
        memory.gift = id;
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        if (value <= 0) {
            react(npc, player, value);
            return "regalo_feo";
        }
        // lo mismo una y otra vez cansa
        int gain = Math.min(Math.max(1, value >> Math.min(memory.repeats, 4)), GIFTS_PER_DAY - memory.giftToday);
        memory.giftToday += gain;
        react(npc, player, gain);
        Reputation.add(player, npc.getKingdom(), Math.max(1, gain / 4));
        return gain >= 10 ? "regalo_encanta" : gain >= 3 ? "regalo_gusta" : "regalo_nada";
    }

    /** Cuanto aprecia un regalo; negativo si es un insulto. */
    private static int worth(ItemStack stack, FactionNpcEntity npc) {
        if (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.SPIDER_EYE) || stack.is(Items.PUFFERFISH)) {
            return -8;
        }
        int value = switch (stack.getRarity()) {
            case COMMON -> 1;
            case UNCOMMON -> 7;
            case RARE -> 11;
            case EPIC -> 16;
        };
        FoodProperties food = stack.getFoodProperties(npc);
        value = Math.max(value, food == null ? 0 : Math.min(6, food.getNutrition() / 2 + 1));
        if (stack.is(ItemTags.FLOWERS)) {
            value = Math.max(value, 3);
        }
        if (stack.is(Items.DIAMOND) || stack.is(Items.NETHERITE_SCRAP)) {
            value = 14;
        } else if (stack.is(Items.NETHERITE_INGOT) || stack.is(Items.EMERALD_BLOCK) || stack.is(Items.DIAMOND_BLOCK) || stack.is(Items.GOLD_BLOCK)) {
            value = 20;
        } else if (stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT)) {
            value = Math.max(value, 7);
        } else if (stack.is(Items.IRON_INGOT) || stack.is(Items.BOOK) || stack.is(Items.LAPIS_LAZULI) || stack.is(Items.AMETHYST_SHARD)) {
            value = Math.max(value, 4);
        }
        if (stack.isEnchanted()) {
            value += 5;
        }
        if (likes(npc.getKingdom(), stack)) {
            value += 8;
        }
        return npc.mind().personality() == Personality.CODICIOSO && value >= 7 ? value * 3 / 2 : value;
    }

    /** Lo que gusta en cada reino, ademas de lo que vale. */
    private static boolean likes(Kingdom kingdom, ItemStack stack) {
        return switch (kingdom) {
            case PATER_1 -> stack.is(Items.BREAD) || stack.is(Items.GOLD_INGOT) || stack.is(Items.CANDLE);
            case PATER_2 -> stack.is(Items.FEATHER) || stack.is(Items.QUARTZ) || stack.is(Items.GOLD_INGOT);
            case FILIS -> stack.is(ItemTags.FLOWERS) || stack.is(Items.COD) || stack.is(Items.SALMON) || stack.is(Items.BAMBOO);
            case DEIROS_1 -> stack.is(Items.COCOA_BEANS) || stack.is(Items.MELON_SLICE) || stack.is(Items.HONEYCOMB);
            case DEIROS_2 -> stack.is(Items.BLAZE_ROD) || stack.is(Items.MAGMA_CREAM) || stack.is(Items.COOKED_BEEF);
            case LUNA -> stack.is(Items.AMETHYST_SHARD) || stack.is(Items.ENDER_PEARL) || stack.is(Items.GLOWSTONE_DUST) || stack.is(Items.LAPIS_LAZULI);
            case MEIDRIS_1 -> stack.is(Items.HONEY_BOTTLE) || stack.is(Items.SWEET_BERRIES) || stack.is(ItemTags.SAPLINGS);
            case MEIDRIS_2 -> stack.is(Items.GLOW_BERRIES) || stack.is(ItemTags.SAPLINGS) || Block.byItem(stack.getItem()) == Blocks.FLOWERING_AZALEA;
            case HEREJE -> stack.is(Items.COOKED_BEEF) || stack.is(Items.COOKED_PORKCHOP) || stack.is(Items.IRON_INGOT);
            case NYTHROS_1 -> stack.is(Items.BOOK) || stack.is(Items.INK_SAC) || stack.is(Items.GLOW_INK_SAC) || stack.is(Items.PAPER);
            case NYTHROS_2 -> stack.is(Items.ENDER_EYE) || stack.is(Items.CHORUS_FRUIT) || stack.is(Items.ECHO_SHARD) || stack.is(Items.BOOK);
            case TEMPO -> stack.is(Items.CLOCK) || stack.is(Items.REDSTONE);
        };
    }
}
