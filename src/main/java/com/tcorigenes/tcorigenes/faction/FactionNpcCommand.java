// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.datafixers.util.Pair;
import com.tcorigenes.tcorigenes.faction.entity.FactionNpcEntity;
import com.tcorigenes.tcorigenes.faction.kingdom.KingdomStructure;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * /factionnpc spawn <reino> [guardia] — invoca un habitante de ese reino en la posicion del jugador.
 * /factionnpc locate <reino> — busca su ciudad mas cercana en esta dimension, generada o no.
 */
public final class FactionNpcCommand {
    private FactionNpcCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("factionnpc")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("spawn")
                        .then(kingdom().executes(ctx -> spawn(ctx, false))
                                .then(Commands.literal("guardia").executes(ctx -> spawn(ctx, true)))))
                .then(Commands.literal("locate").then(kingdom().executes(FactionNpcCommand::locate))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> kingdom() {
        return Commands.argument("reino", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(Kingdom.values()).filter(kingdom -> kingdom != Kingdom.TEMPO).map(Kingdom::id), builder));
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx, boolean guard) {
        CommandSourceStack source = ctx.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("pa.msg.a5e680cd8a"));
            return 0;
        }
        Kingdom kingdom = Kingdom.byId(StringArgumentType.getString(ctx, "reino"));
        if (kingdom == null) {
            source.sendFailure(Component.translatable("pa.msg.5cb1475034"));
            return 0;
        }
        FactionNpcEntity npc = ModEntityTypes.FACTION_NPC.get().create(player.serverLevel());
        if (npc != null) {
            npc.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
            npc.settle(kingdom, guard, player.getRandom());
            player.serverLevel().addFreshEntity(npc);
            source.sendSuccess(() -> Component.translatable("pa.msg.210d93594f", kingdom.getDisplayName()), true);
        }
        return 1;
    }

    private static int locate(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        Kingdom kingdom = Kingdom.byId(StringArgumentType.getString(ctx, "reino"));
        if (kingdom == null) {
            source.sendFailure(Component.translatable("pa.msg.5cb1475034"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());
        List<Holder<Structure>> cities = level.registryAccess().registryOrThrow(Registries.STRUCTURE).holders()
                .filter(h -> h.value() instanceof KingdomStructure city && city.kingdom().equals(kingdom.id()))
                .<Holder<Structure>>map(h -> h).toList();
        Pair<BlockPos, Holder<Structure>> found = cities.isEmpty() ? null
                : level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(cities), from, 100, false);
        if (found == null) {
            source.sendFailure(Component.translatable("pa.msg.b9254e6979", kingdom.getDisplayName()));
            return 0;
        }
        BlockPos at = found.getFirst();
        String distance = String.format(Locale.ROOT, "%.0f", Math.hypot(at.getX() - from.getX(), at.getZ() - from.getZ()));
        source.sendSuccess(() -> Component.translatable("pa.m.camp_nearest", kingdom.getDisplayName(), at.getX(), at.getZ(), distance), false);
        return 1;
    }
}
