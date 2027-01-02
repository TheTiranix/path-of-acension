// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import com.tcorigenes.tcorigenes.block.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegistryObject;

/** Los bloques propios de Tidal Ossuary, Synthetic Wasteland, la Luna y Ashen Realm. Texturas, modelos y nombres: tools/gen_realm_blocks.py. */
public final class RealmBlocks {
    public static final List<RegistryObject<Item>> ITEMS = new ArrayList<>();

    static {
        cube("abyssal_stone", MapColor.TERRACOTTA_BLUE, 2.5F, SoundType.DEEPSLATE, 0);
        cube("abyssal_silt", MapColor.COLOR_BLACK, 0.7F, SoundType.SOUL_SAND, 0);
        cube("cyclopean_bricks", MapColor.TERRACOTTA_CYAN, 4.0F, SoundType.DEEPSLATE_BRICKS, 0);
        cube("cyclopean_glyph", MapColor.COLOR_CYAN, 4.0F, SoundType.DEEPSLATE_BRICKS, 7);
        cube("abyssal_flesh", MapColor.COLOR_BLUE, 1.0F, SoundType.SLIME_BLOCK, 0);
        pillar("leviathan_bone", MapColor.TERRACOTTA_LIGHT_BLUE, 2.0F, SoundType.BONE_BLOCK);
        cube("barnacle_stone", MapColor.TERRACOTTA_BLUE, 2.5F, SoundType.DEEPSLATE, 0);
        cube("pale_skin", MapColor.TERRACOTTA_WHITE, 1.0F, SoundType.SLIME_BLOCK, 0);
        cube("veined_flesh", MapColor.TERRACOTTA_PURPLE, 1.0F, SoundType.SLIME_BLOCK, 0);
        cube("abyssal_eye", MapColor.COLOR_CYAN, 1.0F, SoundType.SLIME_BLOCK, 6);
        cube("drowned_face", MapColor.TERRACOTTA_WHITE, 1.0F, SoundType.SLIME_BLOCK, 0);
        cube("lumen_coral", MapColor.COLOR_CYAN, 1.0F, SoundType.CORAL_BLOCK, 12);
        cube("gloom_coral", MapColor.COLOR_PURPLE, 1.0F, SoundType.CORAL_BLOCK, 7);
        plant("lumen_fan", 8, false);
        plant("abyss_kelp", 0, true);
        plant("lure_stalk", 11, false);
        plant("tube_worms", 4, false);
        plant("salt_thorn", 0, false);
        cube("dry_earth", MapColor.DIRT, 0.6F, SoundType.ROOTED_DIRT, 0);
        cube("dust_soil", MapColor.DIRT, 0.5F, SoundType.GRAVEL, 0);
        plant("dry_stalk", 0, false);
        cube("scrap_ground", MapColor.TERRACOTTA_BROWN, 0.9F, SoundType.GRAVEL, 0);
        cube("rusted_plating", MapColor.TERRACOTTA_ORANGE, 3.0F, SoundType.COPPER, 0);
        cube("alloy_plating", MapColor.COLOR_GRAY, 4.0F, SoundType.NETHERITE_BLOCK, 0);
        cube("hazard_plating", MapColor.COLOR_YELLOW, 4.0F, SoundType.NETHERITE_BLOCK, 0);
        cube("vent_grate", MapColor.METAL, 3.0F, SoundType.COPPER, 0);
        cube("circuit_board", MapColor.TERRACOTTA_GRAY, 3.0F, SoundType.METAL, 0); // la chapa estriada: conserva el nombre de antes para los mundos que ya la tienen
        cube("brass_plating", MapColor.GOLD, 3.0F, SoundType.COPPER, 0);
        cube("gear_casing", MapColor.PODZOL, 3.0F, SoundType.COPPER, 0);
        cube("sooty_bricks", MapColor.TERRACOTTA_BROWN, 2.5F, SoundType.DEEPSLATE_BRICKS, 0);
        add("neon_cyan", p -> new NeonBlock(p, 0x3CF2FF), hard(MapColor.COLOR_CYAN, 1.0F, SoundType.GLASS, 8));
        add("neon_magenta", p -> new NeonBlock(p, 0xFF3CC8), hard(MapColor.COLOR_MAGENTA, 1.0F, SoundType.GLASS, 8));
        add("neon_amber", p -> new NeonBlock(p, 0xFFB030), hard(MapColor.COLOR_ORANGE, 1.0F, SoundType.GLASS, 11));
        cube("alloy_neon_cyan", MapColor.COLOR_CYAN, 4.0F, SoundType.NETHERITE_BLOCK, 6); // chapa con una linea de neon
        cube("alloy_neon_magenta", MapColor.COLOR_MAGENTA, 4.0F, SoundType.NETHERITE_BLOCK, 6); // chapa con una linea de neon
        cube("rusted_neon_amber", MapColor.COLOR_ORANGE, 4.0F, SoundType.NETHERITE_BLOCK, 6); // chapa con una linea de neon
        pillar("tesla_coil", MapColor.COLOR_ORANGE, 3.0F, SoundType.COPPER);
        cube("tesla_core", MapColor.COLOR_LIGHT_BLUE, 2.0F, SoundType.GLASS, 15);
        plant("wire_sprout", 0, false);
        plant("rebar", 0, false);
        cube("moon_dust", MapColor.COLOR_LIGHT_GRAY, 0.6F, SoundType.SAND, 0);
        cube("bright_moon_dust", MapColor.WOOL, 0.6F, SoundType.SAND, 0);
        cube("moon_rock", MapColor.STONE, 2.0F, SoundType.STONE, 0);
        cube("moon_basalt", MapColor.COLOR_GRAY, 2.5F, SoundType.BASALT, 0);
        add("black_steel_ore", p -> new DropExperienceBlock(p, UniformInt.of(3, 7)), hard(MapColor.STONE, 4.5F, SoundType.DEEPSLATE, 0));
        cube("occult_bricks", MapColor.TERRACOTTA_PURPLE, 3.0F, SoundType.DEEPSLATE_BRICKS, 0);
        cube("occult_glyph", MapColor.COLOR_PURPLE, 3.0F, SoundType.DEEPSLATE_BRICKS, 9);
        cube("occult_tiles", MapColor.COLOR_BLACK, 3.0F, SoundType.DEEPSLATE_TILES, 0);
        pillar("occult_pillar", MapColor.COLOR_GRAY, 3.0F, SoundType.DEEPSLATE);
        cube("impact_glass", MapColor.COLOR_GREEN, 1.5F, SoundType.GLASS, 3);
        add("ashen_sand", p -> new SandBlock(0xE4DDD0, p), BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.5F).sound(SoundType.SAND));
        pillar("ashen_sandstone", MapColor.QUARTZ, 0.9F, SoundType.STONE);
        cube("ashen_bricks", MapColor.QUARTZ, 2.0F, SoundType.STONE, 0);
        cube("ashen_sun_carving", MapColor.QUARTZ, 2.0F, SoundType.STONE, 9);
        cube("cracked_salt", MapColor.SNOW, 0.8F, SoundType.CALCITE, 0);
        cube("sun_crystal", MapColor.COLOR_ORANGE, 1.5F, SoundType.AMETHYST, 11);
        cube("sky_crystal", MapColor.COLOR_LIGHT_BLUE, 1.5F, SoundType.AMETHYST, 9);
        plant("sun_crystal_cluster", 9, false);
        plant("sky_crystal_cluster", 7, false);
        add("ashen_cactus", Cactus::new, hard(MapColor.COLOR_CYAN, 0.8F, SoundType.WOOL, 3));
        plant("cactus_bloom", 0, false);
        plant("glass_reed", 0, false);
        plant("eye_bulb", 5, false);
        plant("ember_brush", 6, false);
        cube("oasis_turf", MapColor.WARPED_NYLIUM, 0.6F, SoundType.MOSS, 0);
        pillar("oasis_palm_log", MapColor.QUARTZ, 2.0F, SoundType.WOOD);
        add("oasis_palm_fronds", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion().isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false));
        plant("oasis_lily", 0, false);
    }

    private RealmBlocks() {
    }

    /** En los mundos que ya tenian armarios de servidores, que no existen mas, queda chapa oxidada. */
    @Mod.EventBusSubscriber(modid = "tcorigenes")
    static final class Gone {
        @SubscribeEvent
        public static void onMissing(MissingMappingsEvent event) {
            ResourceLocation rust = ResourceLocation.fromNamespaceAndPath("tcorigenes", "rusted_plating");
            event.getMappings(ForgeRegistries.Keys.BLOCKS, "tcorigenes").stream().filter(m -> m.getKey().getPath().equals("server_rack")).forEach(m -> m.remap(ForgeRegistries.BLOCKS.getValue(rust)));
            event.getMappings(ForgeRegistries.Keys.ITEMS, "tcorigenes").stream().filter(m -> m.getKey().getPath().equals("server_rack")).forEach(m -> m.remap(ForgeRegistries.ITEMS.getValue(rust)));
        }
    }

    /** Hay que nombrar la clase durante el alta para que se llenen los registros. */
    public static void register() {
    }

    private static BlockBehaviour.Properties hard(MapColor color, float strength, SoundType sound, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength, strength * 2.0F).sound(sound).requiresCorrectToolForDrops().lightLevel(state -> light);
    }

    private static void cube(String name, MapColor color, float strength, SoundType sound, int light) {
        BlockBehaviour.Properties properties = hard(color, strength, sound, light);
        if (strength < 1.0F) {
            properties = BlockBehaviour.Properties.of().mapColor(color).strength(strength).sound(sound).lightLevel(state -> light); // la tierra suelta se saca a mano
        }
        add(name, name.equals("tesla_core") ? Core::new : Block::new, properties);
    }

    private static void pillar(String name, MapColor color, float strength, SoundType sound) {
        add(name, RotatedPillarBlock::new, hard(color, strength, sound, 0));
    }

    private static void plant(String name, int light, boolean tall) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(name.contains("crystal") ? SoundType.AMETHYST_CLUSTER : SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
        if (light > 0) {
            properties.emissiveRendering((state, level, pos) -> true);
        }
        add(name, tall ? Tall::new : Plant::new, tall ? properties.offsetType(BlockBehaviour.OffsetType.NONE) : properties);
    }

    private static void add(String name, Function<BlockBehaviour.Properties, Block> maker, BlockBehaviour.Properties properties) {
        RegistryObject<Block> block = ModBlocks.BLOCKS.register(name, () -> maker.apply(properties));
        ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }

    /** Vive en tierra o bajo el agua, sobre cualquier cara firme. */
    public static class Plant extends Block implements SimpleWaterloggedBlock {
        private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);

        Plant(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        }

        @Override
        public FluidState getFluidState(BlockState state) {
            return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
            if (!state.canSurvive(level, pos)) {
                return state.getFluidState().createLegacyBlock();
            }
            if (state.getValue(BlockStateProperties.WATERLOGGED)) {
                level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            return state;
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return state.getFluidState().isEmpty();
        }
    }

    /** Se apila; la punta es otro dibujo. */
    private static final class Tall extends Plant {
        private static final BooleanProperty TIP = BooleanProperty.create("tip");

        Tall(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TIP, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TIP);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).is(this) || super.canSurvive(state, level, pos);
        }

        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
            BlockState now = super.updateShape(state, side, other, level, pos, from);
            return now.is(this) && side == Direction.UP ? now.setValue(TIP, !other.is(this)) : now;
        }
    }

    private static final class Cactus extends Block {
        private static final VoxelShape SHAPE = Block.box(0.5, 0.0, 0.5, 15.5, 16.0, 15.5);

        Cactus(Properties properties) {
            super(properties);
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE; // un poco mas chico que el dibujo: asi se toca y pincha
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            DamageSource source = level.damageSources().cactus();
            entity.hurt(source, 1.0F);
        }
    }

    /** Larga chispas. */
    private static final class Core extends Block {
        Core(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + random.nextGaussian() * 0.9, pos.getY() + 0.5 + random.nextGaussian() * 0.9,
                        pos.getZ() + 0.5 + random.nextGaussian() * 0.9, random.nextGaussian() * 0.08, random.nextGaussian() * 0.08, random.nextGaussian() * 0.08);
            }
        }
    }
}
