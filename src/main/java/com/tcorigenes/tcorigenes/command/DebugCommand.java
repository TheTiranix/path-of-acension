// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.command;

import com.tcorigenes.tcorigenes.faction.realm.War;
import com.tcorigenes.tcorigenes.compat.DebugMagic;
import com.tcorigenes.tcorigenes.knowledge.Bestiary;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.tcorigenes.tcorigenes.knowledge.Knowledge;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** /debug: la lista de todos los comandos del mod, para probarlos con un click; tambien se pueden escribir detras (/debug heaven). /debug allrecipes da todas las recetas. */
@EventBusSubscriber(modid = "tcorigenes")
public final class DebugCommand {
    private static final List<String> COMMANDS = List.of("setrace", "setclass", "setability", "abilitydebug", "grantabilitypoints", "resetskilltree", "skillxp", "despurificar", "favor", "intro",
            "forcesave", "respawnpoint", "overworld", "heaven", "hell", "luna", "ashen_realm", "synthetic_wasteland", "tidal_ossuary", "primal_caves", "weather", "factionnpc", "territorio", "cofres", "rankings", "drops", "elementaldamage");

    private DebugCommand() {
    }

    /** Ultimo de todos, cuando ya estan los demas. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> debug = Commands.literal("debug").requires(s -> s.hasPermission(2)).executes(c -> list(c.getSource()))
                .then(Commands.literal("allrecipes").executes(c -> allRecipes(c.getSource())))
                .then(Commands.literal("allmobs").executes(c -> allMobs(c.getSource())))
                .then(Commands.literal("magic").executes(c -> magic(c.getSource())))
                .then(Commands.literal("attack").executes(c -> attack(c.getSource())));
        for (String name : COMMANDS) {
            CommandNode<CommandSourceStack> real = event.getDispatcher().getRoot().getChild(name);
            if (real != null) {
                LiteralArgumentBuilder<CommandSourceStack> same = Commands.literal(name).requires(real.getRequirement());
                if (!real.getChildren().isEmpty()) { // uno sin opciones es igual (equals) a su copia: al mandarselo al cliente apuntaria a si mismo y no se podria entrar al mundo
                    same.redirect(real);
                }
                debug.then(real.getCommand() == null ? same : same.executes(real.getCommand()));
            }
        }
        event.getDispatcher().register(debug);
    }

    private static int list(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("pa.debug.title").withStyle(ChatFormatting.GOLD), false);
        for (String name : COMMANDS) {
            send(source, name);
        }
        send(source, "debug allrecipes");
        send(source, "debug allmobs");
        send(source, "debug magic");
        send(source, "debug attack");
        return COMMANDS.size() + 4;
    }

    private static void send(CommandSourceStack source, String command) {
        source.sendSuccess(() -> Component.literal("/" + command).withStyle(style -> style.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/" + command + " ")))
                .append(Component.literal("  ").append(Component.translatable("pa.debug." + command.replace(' ', '.'))).withStyle(style -> style.withColor(ChatFormatting.GRAY).withClickEvent(null))), false);
    }

    private static int attack(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        String result = War.attackHere(player);
        source.sendSuccess(() -> Component.translatable("pa.debug.attack." + result), true);
        return result.equals("on") ? 1 : 0;
    }

    private static int magic(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        boolean on = DebugMagic.toggle(player);
        source.sendSuccess(() -> Component.translatable(on ? "pa.debug.magic.on" : "pa.debug.magic.off"), true);
        return 1;
    }

    private static int allMobs(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        int learned = Bestiary.learnAll(player);
        source.sendSuccess(() -> Component.translatable("pa.debug.mobs", learned), true);
        return Math.max(1, learned);
    }

    private static int allRecipes(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        Knowledge.learnAll(player);
        int learned = player.awardRecipes(source.getServer().getRecipeManager().getRecipes());
        source.sendSuccess(() -> Component.translatable("pa.debug.recipes", learned), true);
        return Math.max(1, learned);
    }
}
