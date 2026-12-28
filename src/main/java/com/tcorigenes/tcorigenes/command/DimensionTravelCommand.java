// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tcorigenes.tcorigenes.heaven.HeavenGate;
import com.tcorigenes.tcorigenes.hell.HellEvents;
import com.tcorigenes.tcorigenes.hell.HellGate;
import com.tcorigenes.tcorigenes.realm.MoonHazards;
import com.tcorigenes.tcorigenes.realm.RealmGate;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** /tidal_ossuary, /synthetic_wasteland, /luna y /ashen_realm llevan a esas dimensiones, /primal_caves a la de Alex's Caves y /overworld de vuelta. /heaven y /hell: viajan a las dimensiones Heaven (la entrada del Cielo de Pater, ver HeavenGate) y Hell (la caida al Infierno, ver HellGate). */
public final class DimensionTravelCommand {
    public static final ResourceKey<Level> HEAVEN = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", "heaven"));
    public static final ResourceKey<Level> HELL = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("tcorigenes", "hell"));

    private static final List<String> HELL_STOPS = List.of("caronte", "cerbero", "minos", "alecto", "deiros");

    private DimensionTravelCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("heaven").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayer();
            return player != null && HeavenGate.ascend(player) ? 1 : missing(c.getSource());
        }));
        dispatcher.register(Commands.literal("hell").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayer();
            return player != null && HellGate.arrive(player) ? 1 : missing(c.getSource());
        }).then(Commands.argument("lugar", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(HELL_STOPS, b)).executes(c -> { // a la puerta de un guardian, con lo que sueltan los anteriores
            ServerPlayer player = c.getSource().getPlayer();
            int stop = HELL_STOPS.indexOf(StringArgumentType.getString(c, "lugar"));
            return player != null && stop >= 0 && HellEvents.visit(player, stop) ? 1 : missing(c.getSource());
        })));
        dispatcher.register(Commands.literal("luna").requires(s -> s.hasPermission(2)).then(Commands.literal("meteoritos").executes(c -> { // hace empezar la lluvia
            var moon = c.getSource().getServer().getLevel(MoonHazards.MOON);
            if (moon == null) {
                return missing(c.getSource());
            }
            MoonHazards.force(moon);
            return 1;
        })));
        dispatcher.register(Commands.literal("primal_caves").requires(s -> s.hasPermission(2)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayer();
            return player != null && RealmGate.descend(player) ? 1 : missing(c.getSource());
        }));
        dispatcher.register(Commands.literal("overworld").requires(s -> s.hasPermission(2)).executes(c -> home(c.getSource())));
        for (String realm : List.of("tidal_ossuary", "synthetic_wasteland", "luna", "ashen_realm")) {
            dispatcher.register(Commands.literal(realm).requires(s -> s.hasPermission(2)).executes(c -> {
                ServerPlayer player = c.getSource().getPlayer();
                return player != null && RealmGate.arrive(player, realm) ? 1 : missing(c.getSource());
            }));
        }
    }

    private static int home(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        RealmGate.goHome(player);
        return 1;
    }

    private static int missing(CommandSourceStack source) {
        source.sendFailure(Component.literal("Esa dimension no esta disponible (falta el datapack de la mod en el mundo)."));
        return 0;
    }
}
