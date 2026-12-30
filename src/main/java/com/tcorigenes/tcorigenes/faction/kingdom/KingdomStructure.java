// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.faction.kingdom;

import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.util.RandomSource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tcorigenes.tcorigenes.faction.ModStructureTypes;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraftforge.fml.ModList;

/** Ciudad de un reino. Busca un lugar parejo para el tamaño que le toca y, si no entra, prueba con uno menor. */
public class KingdomStructure extends Structure {
    public enum Mode implements StringRepresentable {
        /** Sobre el terreno. */
        GROUND("ground"),
        /** Flotando bien por encima de lo mas alto que haya debajo. */
        SKY("sky"),
        /** En una caverna que se excava (Nether). */
        CAVE("cave");

        static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        private final String id;

        Mode(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    public static final Codec<KingdomStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            Codec.STRING.fieldOf("kingdom").forGetter(s -> s.kingdom),
            Mode.CODEC.optionalFieldOf("mode", Mode.GROUND).forGetter(s -> s.mode)
    ).apply(instance, KingdomStructure::new));

    /** Desnivel maximo entre el 10% mas alto y el 10% mas bajo del lugar, por tamaño. */
    private static final int[] MAX_SLOPE = {14, 16, 18};
    /** Muestras de altura por lado, por tamaño. */
    private static final int[] SAMPLES = {5, 6, 7};
    private static final int CAVE_FLOOR = 39;
    private static final int SKY_GAP = 50;
    /** Bloques que ocupa la ciudad flotante por encima de su suelo. */
    private static final int SKY_TOP = 62;

    private final String kingdom;
    private final Mode mode;

    public KingdomStructure(StructureSettings settings, String kingdom, Mode mode) {
        super(settings);
        this.kingdom = kingdom;
        this.mode = mode;
    }

    public String kingdom() {
        return kingdom;
    }

    Mode mode() {
        return mode;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        if (mode != Mode.CAVE && Founders.blocks(context.chunkGenerator(), context.chunkPos())) {
            return Optional.empty();
        }
        int wanted = wanted(context.random());
        long seed = context.random().nextLong();
        // el bioma primero: es lo barato, y casi siempre es lo que descarta el lugar
        int y = mode == Mode.CAVE ? CAVE_FLOOR : height(context, x, z, Heightmap.Types.WORLD_SURFACE_WG);
        if (!context.validBiome().test(biome(context.biomeSource(), context.randomState(), x, y, z))) {
            return Optional.empty();
        }
        for (int size = mode == Mode.CAVE ? Math.min(wanted, 1) : wanted; size >= 0; size--) {
            int floor = floor(context, x, z, size);
            if (floor != Integer.MIN_VALUE && !nearLandmark(context, x, z, Cities.RADIUS[size])) {
                int chosen = size;
                int quarters = quarters(context, x, z, size, floor);
                BlockPos center = new BlockPos(x, floor, z);
                // el bioma se vuelve a mirar en esta posicion, asi que va a la altura del terreno y no a la de la ciudad
                return Optional.of(new GenerationStub(new BlockPos(x, y, z),
                        builder -> builder.addPiece(new KingdomPiece(kingdom, chosen, seed, mode, center, context.heightAccessor(), quarters))));
            }
        }
        return Optional.empty();
    }

    /** De que tamaño va a querer ser la ciudad que empiece en ese chunk; si no entra, sale mas chica. */
    static int wanted(long seed, ChunkPos chunk) {
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L)); // como Structure.GenerationContext
        random.setLargeFeatureSeed(seed, chunk.x, chunk.z);
        return wanted(random);
    }

    private static int wanted(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? 2 : roll < 8 ? 1 : 0;
    }

    private static Holder<Biome> biome(BiomeSource source, RandomState state, int x, int y, int z) {
        return source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.sampler());
    }

    /** El mismo bioma que mira findGenerationPoint para una ciudad de superficie o flotante en ese chunk. */
    static Holder<Biome> biome(ChunkGenerator generator, RandomState state, LevelHeightAccessor heights, ChunkPos chunk) {
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        return biome(generator.getBiomeSource(), state, x, generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, state) - 1, z);
    }

    /** Altura del suelo de la ciudad, o MIN_VALUE si ahi no entra. */
    private int floor(GenerationContext context, int cx, int cz, int size) {
        if (mode == Mode.CAVE) {
            return CAVE_FLOOR;
        }
        int n = SAMPLES[size];
        int radius = Cities.RADIUS[size];
        int[] heights = new int[n * n];
        int count = 0;
        int wet = 0;
        int sea = context.chunkGenerator().getSeaLevel(); // mas arriba no hay agua: medir cada columna cuesta
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double dx = (i * 2.0 / (n - 1) - 1) * radius;
                double dz = (j * 2.0 / (n - 1) - 1) * radius;
                if (Math.hypot(dx, dz) > radius * 1.15) {
                    continue;
                }
                int h = height(context, cx + (int) dx, cz + (int) dz, Heightmap.Types.WORLD_SURFACE_WG);
                if (mode == Mode.GROUND && h <= sea && h > height(context, cx + (int) dx, cz + (int) dz, Heightmap.Types.OCEAN_FLOOR_WG)) {
                    wet++;
                }
                heights[count++] = h;
            }
        }
        heights = Arrays.copyOf(heights, count);
        Arrays.sort(heights);
        if (mode == Mode.SKY) {
            int top = context.heightAccessor().getMaxBuildHeight() - SKY_TOP;
            int wanted = Math.max(heights[count - 1], context.chunkGenerator().getSeaLevel()) + SKY_GAP;
            return wanted > top ? Integer.MIN_VALUE : wanted;
        }
        // Filis vive en la costa: se banca mas agua
        if (wet > count * (kingdom.equals("filis") ? 0.35 : 0.25) || heights[count * 9 / 10] - heights[count / 10] > MAX_SLOPE[size]) {
            return Integer.MIN_VALUE;
        }
        return Math.max(heights[count / 2], context.chunkGenerator().getSeaLevel() + 1);
    }

    /** Muestras por lado en cada barrio, y cuanto puede sobresalir o hundirse el terreno respecto del piso de la ciudad. */
    private static final int PROBES = 6;
    private static final int ABOVE = 22;
    private static final int BELOW = 16;

    /**
     * Que barrios de afuera entran, uno por bit (ver Town). No hace falta que esten los cuatro: donde hay una montaña o el mar la ciudad termina antes.
     */
    private int quarters(GenerationContext context, int cx, int cz, int size, int floor) {
        int out = 0;
        int radius = Cities.RADIUS[size];
        for (int part = 1; part <= 4; part++) {
            int all = 0;
            int good = 0;
            int wet = 0;
            for (int i = 0; i < PROBES && mode != Mode.CAVE; i++) {
                for (int j = 0; j < PROBES; j++) {
                    int dx = (int) ((i + 0.5) * 2 * radius / PROBES);
                    int dz = (int) ((j + 0.5) * 2 * radius / PROBES);
                    double far = Math.hypot(dx, dz);
                    if (far < radius || far > radius * 2.1) {
                        continue;
                    }
                    int x = cx + dx * Town.sideX(part);
                    int z = cz + dz * Town.sideZ(part);
                    int h = height(context, x, z, Heightmap.Types.WORLD_SURFACE_WG);
                    all++;
                    good += mode == Mode.SKY ? h < floor - 28 ? 1 : 0 : h <= floor + ABOVE && h >= floor - BELOW ? 1 : 0;
                    wet += mode == Mode.GROUND && h <= context.chunkGenerator().getSeaLevel() && h > height(context, x, z, Heightmap.Types.OCEAN_FLOOR_WG) ? 1 : 0;
                }
            }
            // el techo es parejo en el Nether: ahi se excava siempre
            if (mode == Mode.CAVE || good >= all * (mode == Mode.SKY ? 1.0 : 0.8) && wet <= all * (kingdom.equals("filis") ? 0.45 : 0.35)) {
                out |= 1 << part - 1;
            }
        }
        return out;
    }

    /** Altura del bloque mas alto de la columna. */
    private static int height(GenerationContext context, int x, int z, Heightmap.Types type) {
        return context.chunkGenerator().getBaseHeight(x, z, type, context.heightAccessor(), context.randomState()) - 1;
    }

    /** En Twilight Forest los jefes viven en una grilla fija: ahi no va una ciudad encima. */
    private static boolean nearLandmark(GenerationContext context, int x, int z, int radius) {
        if (!ModList.get().isLoaded("twilightforest") || !context.chunkGenerator().getClass().getName().startsWith("twilightforest.")) {
            return false;
        }
        try {
            BlockPos landmark = (BlockPos) Class.forName("twilightforest.util.LegacyLandmarkPlacements")
                    .getMethod("getNearestCenterXZ", int.class, int.class).invoke(null, x >> 4, z >> 4);
            return Math.hypot(landmark.getX() - x, landmark.getZ() - z) < radius + 45;
        } catch (ReflectiveOperationException | ClassCastException e) {
            return false;
        }
    }

    @Override
    public StructureType<?> type() {
        return ModStructureTypes.KINGDOM;
    }
}
