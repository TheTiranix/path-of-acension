// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * La estructura que va alrededor de las mesas de nivel 3 y 4: sin ella no abren. Cada capa se lee como se ve desde arriba, con la mesa (T) en el medio de la de abajo, a la misma altura que el resto; es igual por los cuatro
 * lados, asi que no importa para donde se mire. De aca salen tambien los planos del manual (TableManual).
 */
public enum TableRig {
    TIER3("tier3", new String[] {"D.C.D", ".....", "C.T.C", ".....", "D.C.D"},
            new String[] {"A.R.A", ".....", "R...R", ".....", "A.R.A"}),
    TIER4("tier4", new String[] {"....D....", ".O.....O.", "...L.L...", "..L...L..", "D...T...D", "..L...L..", "...L.L...", ".O.....O.", "....D...."},
            new String[] {"....S....", ".C.....C.", ".........", ".........", "S.......S", ".........", ".........", ".C.....C.", "....S...."},
            new String[] {"....R....", ".A.....A.", ".........", ".........", "R.......R", ".........", ".........", ".A.....A.", "....R...."},
            new String[] {".........", ".E.....E.", ".........", ".........", ".........", ".........", ".........", ".E.....E.", "........."});

    /** Un material: el que se nombra en el manual, su color en los planos y que bloques sirven. */
    public record Part(Block block, int color, Predicate<BlockState> fits) {
        Part(Block block, int color) {
            this(block, color, state -> state.is(block));
        }
    }

    private static final Map<Character, Part> PARTS = Map.of(
            'D', new Part(Blocks.POLISHED_DEEPSLATE, 0x4A4A52),
            'C', new Part(Blocks.CUT_COPPER, 0xC06A3C, TableRig::isCopper),
            'A', new Part(Blocks.AMETHYST_BLOCK, 0x9A5CE0),
            'R', new Part(Blocks.LIGHTNING_ROD, 0xE08A50),
            'O', new Part(Blocks.CRYING_OBSIDIAN, 0x4A1A8C),
            'L', new Part(Blocks.REDSTONE_LAMP, 0xC02828),
            'S', new Part(Blocks.SEA_LANTERN, 0x4CA8A0),
            'E', new Part(Blocks.END_ROD, 0xB8A888));

    public final String id;
    final String[][] layers;

    TableRig(String id, String[]... layers) {
        this.id = id;
        this.layers = layers;
    }

    /** Cualquier bloque entero de cobre, liso o cortado, con o sin cera y en el verde que este. */
    private static boolean isCopper(BlockState state) {
        return ForgeRegistries.BLOCKS.getKey(state.getBlock()).toString().matches("minecraft:(waxed_)?(copper_block|(exposed|weathered|oxidized)_copper|((exposed|weathered|oxidized)_)?cut_copper)");
    }

    static Part part(char letter) {
        return PARTS.get(letter);
    }

    /** Cuantos hacen falta de cada material, en el orden en que aparecen de abajo hacia arriba. */
    Map<Part, Integer> materials() {
        Map<Part, Integer> all = new LinkedHashMap<>();
        for (String[] layer : this.layers) {
            for (String row : layer) {
                row.chars().mapToObj(c -> PARTS.get((char) c)).filter(part -> part != null).forEach(part -> all.merge(part, 1, Integer::sum));
            }
        }
        return all;
    }

    /** True si la estructura esta entera. Si no, le dice cuanto falta y que lea el manual, y marca en el aire los lugares vacios con el color de su material. */
    public boolean ready(Level level, BlockPos table, Player player) {
        List<BlockPos> missing = new ArrayList<>();
        List<Part> needed = new ArrayList<>();
        int half = this.layers[0].length / 2;
        for (int y = 0; y < this.layers.length; y++) {
            for (int z = 0; z <= 2 * half; z++) {
                for (int x = 0; x <= 2 * half; x++) {
                    Part part = PARTS.get(this.layers[y][z].charAt(x));
                    BlockPos at = table.offset(x - half, y, z - half);
                    if (part != null && !part.fits().test(level.getBlockState(at))) {
                        missing.add(at);
                        needed.add(part);
                    }
                }
            }
        }
        if (missing.isEmpty()) {
            return true;
        }
        player.sendSystemMessage(Component.translatable("pa.rig.missing", missing.size(), Component.translatable("pa.rig.book." + this.id).withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.RED));
        if (level instanceof ServerLevel server && player instanceof ServerPlayer seer) {
            for (int i = 0; i < missing.size(); i++) {
                BlockPos at = missing.get(i);
                server.sendParticles(seer, new DustParticleOptions(Vec3.fromRGB24(needed.get(i).color()).toVector3f(), 1.6F), false, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.0);
            }
            server.playSound(null, table, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return false;
    }
}
