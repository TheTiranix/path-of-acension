// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tcorigenes.tcorigenes.networking.Networking;
import com.tcorigenes.tcorigenes.networking.packet.StormPacket;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** /weather sandstorm light|medium|strong|extreme [segundos], y stop. Es la de Ashen Realm, este donde este el que la pide. */
@EventBusSubscriber(modid = "tcorigenes")
public final class StormOrders {
    /** La fuerte es la peor que sale sola; la extrema, solo con el comando. */
    private static final Map<String, Float> POWER = Map.of("light", 0.35F, "medium", 0.58F, "strong", 0.90F, "extreme", 1.7F);
    private static final int LASTS = 180;
    private static StormPacket last;

    private StormOrders() {
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> storm = Commands.literal("sandstorm");
        POWER.forEach((name, power) -> storm.then(Commands.literal(name).executes(c -> order(c.getSource(), name, power, LASTS))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 3600)).executes(c -> order(c.getSource(), name, power, IntegerArgumentType.getInteger(c, "seconds"))))));
        storm.then(Commands.literal("stop").executes(c -> order(c.getSource(), "stop", 0.0F, 600)));
        event.getDispatcher().register(Commands.literal("weather").requires(s -> s.hasPermission(2)).then(storm));
    }

    private static int order(CommandSourceStack source, String name, float power, int seconds) {
        last = new StormPacket(source.getServer().overworld().getGameTime(), seconds * 20, power);
        AshenWeather.order(last.time(), last.length(), last.power());
        source.getServer().getPlayerList().getPlayers().forEach(player -> Networking.sendToPlayer(player, last));
        source.sendSuccess(() -> Component.translatable("pa.msg.storm." + name, seconds), true);
        return 1;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Networking.sendToPlayer(player, last == null ? new StormPacket(0, 0, 0.0F) : last);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        last = null;
        AshenWeather.order(0, 0, 0.0F);
    }
}
