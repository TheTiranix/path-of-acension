// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.world;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Losas del suelo de cada dimension: donde el terreno sube de a un bloque, el escalon de abajo lleva media losa de lo mismo que pisa. Se ponen una sola vez, al terminar de decorar
 * cada pedazo de mundo, y mirando alturas que el juego ya tiene anotadas: el terreno plano no cuesta nada. La lista sale de tools/gen_slabs.py.
 */
public final class SurfaceSlabs {
    /** De que es, que queda abajo de la losa (pasto -> tierra) y si la losa ya existe en el juego. */
    private record Ground(String kind, String under, String slab) {
    }

    private record Step(BlockState slab, BlockState under) {
    }

    private static final Map<String, Ground> GROUNDS = load();
    public static final Map<String, RegistryObject<Block>> BLOCKS = new LinkedHashMap<>();
    private static volatile Map<Block, Step> steps; // lo arman los hilos que generan mundo

    private SurfaceSlabs() {
    }

    private static Map<String, Ground> load() {
        String file = "/data/tcorigenes/surface_slabs.json";
        try (var in = Objects.requireNonNull(SurfaceSlabs.class.getResourceAsStream(file), file); var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<LinkedHashMap<String, Ground>>() {
            }.getType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void register() {
        GROUNDS.forEach((base, ground) -> {
            if (ground.slab.startsWith("tcorigenes:") && ModList.get().isLoaded(ResourceLocation.parse(base).getNamespace())) {
                String name = ground.slab.substring("tcorigenes:".length());
                RegistryObject<Block> slab = ModBlocks.BLOCKS.register(name, () -> new GroundSlab(ResourceLocation.parse(base), properties(ground.kind)));
                ModBlocks.ITEMS.register(name, () -> new BlockItem(slab.get(), new Item.Properties()) {
                    @Override
                    public Component getName(ItemStack stack) {
                        return getBlock().getName();
                    }
                });
                BLOCKS.put(base, slab);
            }
        });
    }

    private static BlockBehaviour.Properties properties(String kind) {
        BlockBehaviour.Properties common = BlockBehaviour.Properties.of().isValidSpawn((state, level, pos, type) -> true);
        return switch (kind) {
            case "grass" -> common.mapColor(MapColor.GRASS).strength(0.6F).sound(SoundType.GRASS);
            case "sand" -> common.mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.SAND);
            case "gravel" -> common.mapColor(MapColor.STONE).strength(0.6F).sound(SoundType.GRAVEL);
            case "snow" -> common.mapColor(MapColor.SNOW).strength(0.2F).sound(SoundType.SNOW);
            case "stone" -> common.mapColor(MapColor.STONE).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
            default -> common.mapColor(MapColor.DIRT).strength(0.5F).sound(SoundType.GRAVEL);
        };
    }

    private static Map<Block, Step> steps() {
        if (steps == null) {
            Map<Block, Step> found = new IdentityHashMap<>();
            GROUNDS.forEach((base, ground) -> {
                ResourceLocation id = ResourceLocation.parse(base), slab = ResourceLocation.parse(ground.slab), under = ResourceLocation.parse(ground.under == null ? base : ground.under);
                if (ForgeRegistries.BLOCKS.containsKey(id) && ForgeRegistries.BLOCKS.containsKey(slab)) {
                    found.put(ForgeRegistries.BLOCKS.getValue(id), new Step(ForgeRegistries.BLOCKS.getValue(slab).defaultBlockState(), ForgeRegistries.BLOCKS.getValue(under).defaultBlockState()));
                }
            });
            steps = found;
        }
        return steps;
    }

    /** Se llama cuando el pedazo de mundo ya tiene todo puesto. Los vecinos tienen al menos el terreno. */
    public static void smooth(WorldGenLevel level, ChunkAccess chunk) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        if (level.dimensionType().hasCeiling()) { // con techo hay varios pisos: se buscan todos
            boolean[] open = new boolean[256]; // si el bloque de arriba de cada columna es aire
            for (int s = chunk.getSectionsCount() - 1; s >= 0; s--) {
                LevelChunkSection section = chunk.getSection(s);
                if (section.hasOnlyAir()) {
                    Arrays.fill(open, true);
                    continue;
                }
                int y0 = chunk.getSectionYFromSectionIndex(s) << 4, low = section.maybeHas(BlockState::isAir) ? 0 : 15; // maciza: solo importa su tapa
                for (int i = 0; i < 256; i++) {
                    int x = i & 15, z = i >> 4;
                    boolean air = open[i];
                    for (int y = 15; y >= low; y--) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (air && !state.isAir()) {
                            step(level, at, x0 + x, y0 + y, z0 + z, state);
                        }
                        air = state.isAir();
                    }
                    open[i] = air;
                }
            }
            return;
        }
        int[] tops = new int[18 * 18]; // lo mas alto del terreno, sin arboles ni nada de lo que se le puso encima
        for (int i = 0; i < tops.length; i++) {
            tops[i] = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x0 - 1 + i % 18, z0 - 1 + i / 18) - 1;
        }
        for (int z = 1; z <= 16; z++) {
            for (int x = 1; x <= 16; x++) {
                int i = z * 18 + x, y = tops[i];
                if (tops[i - 1] == y + 1 || tops[i + 1] == y + 1 || tops[i - 18] == y + 1 || tops[i + 18] == y + 1) {
                    step(level, at, x0 - 1 + x, y, z0 - 1 + z, level.getBlockState(at.set(x0 - 1 + x, y, z0 - 1 + z)));
                }
            }
        }
    }

    /** Pone la losa arriba de ese bloque si es suelo, tiene lugar y al lado el suelo sigue un bloque mas arriba. */
    private static void step(WorldGenLevel level, BlockPos.MutableBlockPos at, int x, int y, int z, BlockState ground) {
        Step step = steps().get(ground.getBlock());
        if (step == null) {
            return;
        }
        BlockState above = level.getBlockState(at.set(x, y + 1, z));
        boolean water = above.is(Blocks.WATER) && above.getFluidState().isSource(), plant = above.getBlock() instanceof TallGrassBlock || above.is(Blocks.TALL_GRASS) || above.is(Blocks.LARGE_FERN);
        if (!above.isAir() && !water && !plant) {
            return;
        }
        boolean rises = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (steps().containsKey(level.getBlockState(at.set(x + side.getStepX(), y + 1, z + side.getStepZ())).getBlock())) {
                BlockState over = level.getBlockState(at.move(Direction.UP));
                if (!over.canOcclude()) {
                    rises = true;
                    break;
                }
            }
        }
        if (!rises) {
            return;
        }
        if (above.getBlock() instanceof DoublePlantBlock) {
            level.setBlock(at.set(x, y + 2, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(at.set(x, y + 1, z), step.slab.setValue(SlabBlock.WATERLOGGED, water), Block.UPDATE_CLIENTS);
        if (step.under != ground) {
            level.setBlock(at.set(x, y, z), step.under, Block.UPDATE_CLIENTS);
        }
    }
}
