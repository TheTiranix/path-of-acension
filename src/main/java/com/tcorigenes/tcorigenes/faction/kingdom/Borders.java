// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import com.mojang.brigadier.CommandDispatcher;
import com.tcorigenes.tcorigenes.faction.Kingdom;
import com.tcorigenes.tcorigenes.faction.social.Reputation;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

/** Lo que se ve de una frontera: el cartel al cruzarla, los mojones con las banderas de los dos lados y el mapa de /territorio. */
@EventBusSubscriber(modid = "tcorigenes")
public final class Borders {
    /** Un cruce cuenta si sigue del otro lado un rato: caminar por el limite no llena la pantalla de carteles. */
    private static final int SURE = 3;
    private static final int[] AROUND = {16, 0, -16, 0, 16};
    private static final int CELL = 160;
    private static final int WIDE = 9;
    private static final int TALL = 5;

    private static final class Crossing {
        @Nullable
        private Kingdom in;
        @Nullable
        private Kingdom next;
        private int seen;
        private boolean started;
    }

    private static final Map<UUID, Crossing> PLAYERS = new HashMap<>();

    private Borders() {
    }

    // ------------------------------------------------------------------ cruzar

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !Atlas.hasGroundCities(player.serverLevel())) {
            return;
        }
        Territory.Claim claim = Territory.at(player.serverLevel(), player.getBlockX(), player.getBlockZ());
        if (!claim.ready()) {
            return;
        }
        Crossing crossing = PLAYERS.computeIfAbsent(player.getUUID(), id -> new Crossing());
        if (crossing.started && claim.kingdom() == crossing.in) {
            crossing.seen = 0;
            return;
        }
        crossing.seen = claim.kingdom() == crossing.next ? crossing.seen + 1 : 1;
        crossing.next = claim.kingdom();
        if (crossing.seen >= SURE) {
            boolean show = crossing.started || claim.kingdom() != null;
            crossing.started = true;
            crossing.in = claim.kingdom();
            crossing.seen = 0;
            if (show) {
                announce(player, claim.kingdom());
            }
        }
    }

    private static void announce(ServerPlayer player, @Nullable Kingdom kingdom) {
        Component title = kingdom == null ? Component.translatable("pa.frontera.nadie").withStyle(ChatFormatting.GRAY)
                : Component.translatable("pa.frontera.tierras", kingdom.getDisplayName()).withStyle(color(kingdom));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 40, 16));
        // de subtitulo solo: el titulo es enorme para algo que se ve seguido
        player.connection.send(new ClientboundSetSubtitleTextPacket(title));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        if (kingdom != null) {
            player.displayClientMessage(relation(player, kingdom), true);
        }
    }

    private static Component relation(ServerPlayer player, Kingdom kingdom) {
        int fame = Reputation.get(player, kingdom);
        String how = kingdom.hates(player) || fame <= Reputation.OUTLAW ? "enemigo" : fame <= Reputation.DISTRUST ? "mal" : fame >= Reputation.FRIEND ? "amigo" : "paz";
        return Component.translatable("pa.frontera." + how).withStyle(how.equals("enemigo") ? ChatFormatting.RED : how.equals("mal") ? ChatFormatting.GOLD
                : how.equals("amigo") ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }

    public static ChatFormatting color(@Nullable Kingdom kingdom) {
        return kingdom == null ? ChatFormatting.DARK_GRAY : switch (kingdom) {
            case PATER_1 -> ChatFormatting.BLUE;
            case PATER_2 -> ChatFormatting.AQUA;
            case FILIS -> ChatFormatting.LIGHT_PURPLE;
            case DEIROS_1 -> ChatFormatting.GOLD;
            case DEIROS_2 -> ChatFormatting.DARK_RED;
            case LUNA -> ChatFormatting.DARK_PURPLE;
            case MEIDRIS_1 -> ChatFormatting.DARK_GREEN;
            case MEIDRIS_2 -> ChatFormatting.GREEN;
            case HEREJE -> ChatFormatting.WHITE;
            case NYTHROS_1 -> ChatFormatting.DARK_AQUA;
            case NYTHROS_2 -> ChatFormatting.DARK_BLUE;
            case TEMPO -> ChatFormatting.YELLOW;
        };
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYERS.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ mojones

    /** Al terminar un chunk: si la frontera pasa por ahi, cada tanto va un mojon con las dos banderas. */
    static void mark(WorldGenLevel level, ChunkPos chunk) {
        if ((chunk.x * 7 + chunk.z * 3 & 3) != 0 || !Atlas.hasGroundCities(level.getLevel())) {
            return;
        }
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        Kingdom here = Territory.natural(level.getLevel(), x, z, true).kingdom();
        for (int i = 0; i < 4; i++) {
            Kingdom there = Territory.natural(level.getLevel(), x + AROUND[i], z + AROUND[i + 1], true).kingdom();
            if (there != here && here != null) {
                raise(level, x, z, here, there, i);
                return;
            }
        }
    }

    private static void raise(WorldGenLevel level, int x, int z, Kingdom here, @Nullable Kingdom there, int side) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos at = new BlockPos(x, y, z);
        BlockState under = level.getBlockState(at.below());
        if (!under.isSolidRender(level, at.below()) || !under.getFluidState().isEmpty() || !level.getBlockState(at).getFluidState().isEmpty()
                || !Atlas.near(level.getLevel(), x, z, 24, true).isEmpty() || !Outposts.near(level.getLevel(), x, z, 24, true).isEmpty() || !Hamlets.near(level.getLevel(), x, z, 28).isEmpty()) {
            return;
        }
        BlockState wall = Blocks.COBBLESTONE_WALL.defaultBlockState();
        int turn = new int[] {12, 4, 0, 8}[side]; // la bandera mira hacia afuera
        level.setBlock(at.below(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(at, Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(at.above(), wall, Block.UPDATE_CLIENTS);
        level.setBlock(at.above(2), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        boolean along = side < 2; // side 0 y 1: el otro lado queda sobre x
        flag(level, along ? at.south() : at.east(), here, turn + 8 & 15);
        if (there != null) {
            flag(level, along ? at.north() : at.west(), there, turn);
        }
    }

    private static void flag(WorldGenLevel level, BlockPos near, Kingdom kingdom, int turn) {
        BlockPos at = new BlockPos(near.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()), near.getZ());
        if (Math.abs(at.getY() - near.getY()) > 2 || !level.getFluidState(at).isEmpty() || !level.getBlockState(at.below()).isSolidRender(level, at.below())) {
            return;
        }
        Block banner = BuiltInRegistries.BLOCK.get(new ResourceLocation(OutpostPlan.cloth(kingdom.id()) + "_banner"));
        level.setBlock(at, banner.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, turn), Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------ mapa

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("territorio").executes(ctx -> {
            map(ctx.getSource().getPlayerOrException());
            return 1;
        }));
    }

    private static void map(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (!Atlas.hasGroundCities(level)) {
            player.sendSystemMessage(Component.translatable("pa.frontera.sin"));
            return;
        }
        List<Outposts.Outpost> posts = Outposts.near(level, player.getBlockX(), player.getBlockZ(), CELL * WIDE, false);
        Set<Kingdom> shown = new LinkedHashSet<>();
        player.sendSystemMessage(Component.translatable("pa.frontera.mapa", CELL).withStyle(ChatFormatting.YELLOW));
        for (int j = -TALL; j <= TALL; j++) {
            MutableComponent row = Component.empty();
            for (int i = -WIDE; i <= WIDE; i++) {
                int x = player.getBlockX() + i * CELL;
                int z = player.getBlockZ() + j * CELL;
                Territory.Claim claim = Territory.at(level, x, z);
                if (claim.kingdom() != null) {
                    shown.add(claim.kingdom());
                }
                boolean post = posts.stream().anyMatch(o -> Math.abs(o.center().getX() - x) <= CELL / 2 && Math.abs(o.center().getZ() - z) <= CELL / 2);
                String dot = i == 0 && j == 0 ? "✦" : !claim.ready() ? "?" : post ? "⚑" : claim.kingdom() == null ? "□" : "■";
                row.append(Component.literal(dot).withStyle(i == 0 && j == 0 ? ChatFormatting.YELLOW : color(claim.kingdom())));
            }
            player.sendSystemMessage(row);
        }
        MutableComponent legend = Component.empty();
        shown.forEach(k -> legend.append(Component.literal("■ ").append(k.getDisplayName()).append("  ").withStyle(color(k))));
        player.sendSystemMessage(legend.append(Component.translatable("pa.frontera.leyenda").withStyle(ChatFormatting.GRAY)));
    }
}
