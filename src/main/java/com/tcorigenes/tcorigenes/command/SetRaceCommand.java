// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.command;

import com.tcorigenes.tcorigenes.playerclass.ClassAttributeManager;
import com.tcorigenes.tcorigenes.playerclass.capability.PlayerClassProvider;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.tcorigenes.tcorigenes.attributes.RaceAttributeManager;
import com.tcorigenes.tcorigenes.core.Race;
import com.tcorigenes.tcorigenes.core.RaceItemGrant;
import com.tcorigenes.tcorigenes.core.RaceSkillGrant;
import com.tcorigenes.tcorigenes.core.capability.PlayerRaceProvider;
import com.tcorigenes.tcorigenes.core.capability.RaceSync;
import com.tcorigenes.tcorigenes.favor.FavorManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class SetRaceCommand {
    public SetRaceCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("setrace").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("race", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    for (Race race : Race.values()) {
                                        builder.suggest(race.name().toLowerCase());
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    String raceName = StringArgumentType.getString(context, "race").toUpperCase();

                                    try {
                                        Race selectedRace = Race.valueOf(raceName);
                                        player.getCapability(PlayerRaceProvider.PLAYER_RACE_CAPABILITY).ifPresent(race -> {
                                            race.setRace(selectedRace);
                                            RaceAttributeManager.updateAttributes(player, selectedRace);
                                            player.getCapability(PlayerClassProvider.PLAYER_CLASS_CAPABILITY).ifPresent(data -> ClassAttributeManager.updateAttributes(player, data.getPlayerClass())); // la del ritualista depende de la raza
                                            RaceSync.broadcast(player, selectedRace);
                                            RaceSkillGrant.grant(player, selectedRace);
                                            RaceItemGrant.grant(player, selectedRace);
                                            FavorManager.grantRaceStartingFavor(player, selectedRace);
                                            if (selectedRace == Race.HEREJE) {
                                                FavorManager.clampHerejeFavor(player);
                                            }
                                        });
                                        context.getSource().sendSuccess(() -> Component.translatable("pa.msg.fa3160c597", selectedRace.getDisplayName()), true);
                                        return 1;
                                    } catch (IllegalArgumentException e) {
                                        context.getSource().sendFailure(Component.translatable("pa.msg.d23de612cb", raceName));
                                        return 0;
                                    }
                                })
                        )
        );
    }
}
