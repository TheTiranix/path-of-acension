// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.social;

import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.TalkPacket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/** Lo que se puede hacer con un habitante al hablarle: charlar, bromear, regalarle algo y pedirle que te acompañe. */
public final class Bonds {
    public enum Action { OPEN, TALK, JOKE, GIFT, FOLLOW, STAY, HOME, CLOSE }

    /** Desde aca acompaña; un guardia deja su puesto recien con GUARD_FRIEND. */
    public static final int FRIEND = 40;
    public static final int GUARD_FRIEND = 60;
    /** Desde aca se hace el distraido si roba. */
    public static final int INTIMATE = 70;
    /** Con menos que esto no quiere ni hablar. */
    private static final int COLD = -25;
    private static final int TALK_REST = 1200;
    private static final int JOKE_REST = 2400;
    private static final int GIFTS_PER_DAY = 30;
    private static final int COMPANIONS = 3;
    /** Todos los grupos de frases tienen esta cantidad (ver tools/gen_npc_lines.py). */
    private static final int LINES = 3;

    private Bonds() {
    }

    public static void act(ServerPlayer player, FactionNpcEntity npc, Action action) {
        Mind mind = npc.mind();
        if (action == Action.CLOSE || !npc.isAlive() || player.isSpectator() || npc.distanceToSqr(player) > 64.0) {
            mind.listen(null);
            return;
        }
        if (npc.getTarget() == player || mind.isAfter(player) || mind.hasNews()) {
            player.displayClientMessage(line(npc, player, "hostil"), true);
            return;
        }
        mind.listen(player);
        Mind.Memory memory = mind.of(player.getUUID());
        long now = npc.level().getGameTime();
        boolean cold = mind.attitude(player) < COLD;
        String reply = switch (action) {
            case OPEN -> greeting(mind.attitude(player));
            case TALK -> {
                if (cold) {
                    yield "rechazo";
                }
                if (now - memory.talked < TALK_REST) {
                    yield "cansado";
                }
                memory.talked = now;
                react(npc, player, mind.personality().talk + (mind.attitude(player) > 30 ? 1 : 0));
                yield npc.getRandom().nextInt(3) == 0 ? "charla." + npc.getKingdom().id() : "charla." + mind.personality().id();
            }
            case JOKE -> {
                if (cold) {
                    yield "rechazo";
                }
                if (now - memory.joked < JOKE_REST) {
                    yield "cansado";
                }
                memory.joked = now;
                boolean funny = npc.getRandom().nextInt(100) < mind.personality().humor + mind.bond(player) / 4;
                react(npc, player, funny ? 5 : -4);
                yield funny ? "broma_bien" : "broma_mal";
            }
            case GIFT -> gift(npc, player, memory);
            case FOLLOW -> {
                if (mind.bond(player) < (npc.isGuard() ? GUARD_FRIEND : FRIEND) || mind.attitude(player) < 0 || npc.isArcher()) {
                    yield "sigue_no";
                }
                if (companions(player) >= COMPANIONS && !mind.follows(player)) {
                    yield "sigue_muchos";
                }
                mind.follow(player);
                yield "sigue_si";
            }
            case STAY -> {
                if (mind.follows(player)) {
                    mind.stay();
                }
                yield "espera";
            }
            case HOME -> {
                if (mind.follows(player)) {
                    mind.goHome();
                }
                yield "casa";
            }
            default -> "saludo_nuevo";
        };
        Crime crime = mind.crimeOf(player);
        Networking.sendToPlayer(player, new TalkPacket(npc.getId(), mind.bond(player), Reputation.get(player, npc.getKingdom()), mind.personality().ordinal(),
                crime == null ? -1 : crime.ordinal(), mind.follows(player), mind.isWaiting(), npc.isGuard() ? GUARD_FRIEND : FRIEND, line(npc, player, reply)));
    }

    private static Component line(FactionNpcEntity npc, ServerPlayer player, String pool) {
        return Component.translatable("pa.habla." + pool + "." + npc.getRandom().nextInt(LINES), player.getName());
    }

    private static String greeting(int attitude) {
        return attitude < COLD ? "saludo_mal" : attitude < 15 ? "saludo_nuevo" : attitude < FRIEND ? "saludo_conocido" : attitude < INTIMATE ? "saludo_amigo" : "saludo_intimo";
    }

    private static void react(FactionNpcEntity npc, ServerPlayer player, int amount) {
        npc.mind().addBond(player, amount);
        ((ServerLevel) npc.level()).sendParticles(amount > 0 ? ParticleTypes.HEART : ParticleTypes.ANGRY_VILLAGER,
                npc.getX(), npc.getEyeY() + 0.5, npc.getZ(), Mth.clamp(Math.abs(amount) / 2, 1, 6), 0.3, 0.2, 0.3, 0.0);
        npc.playSound(amount > 0 ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, 0.8F, npc.isFemale() ? 1.25F : 0.85F);
    }

    private static int companions(ServerPlayer player) {
        int n = 0;
        for (Entity entity : player.serverLevel().getAllEntities()) {
            n += entity instanceof FactionNpcEntity npc && npc.mind().follows(player) ? 1 : 0;
        }
        return n;
    }

    // ------------------------------------------------------------------ regalos

    private static String gift(FactionNpcEntity npc, ServerPlayer player, Mind.Memory memory) {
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
            case MEIDRIS_2 -> stack.is(Items.GLOW_BERRIES) || stack.is(ItemTags.SAPLINGS) || Block.byItem(stack.getItem()) == net.minecraft.world.level.block.Blocks.FLOWERING_AZALEA;
            case HEREJE -> stack.is(Items.COOKED_BEEF) || stack.is(Items.COOKED_PORKCHOP) || stack.is(Items.IRON_INGOT);
            case TEMPO -> stack.is(Items.CLOCK) || stack.is(Items.REDSTONE);
        };
    }
}
