// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.realm;

import net.minecraft.server.TickTask;
import com.tcorigenes.tcorigenes.block.ModBlocks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * El portal a Primal Caves: un arco de 5x6 que se levanta con el Idolo Primigenio por debajo de la capa 0, apagado. Se enciende con mechero (o carga
 * ignea) en el marco. Del otro lado aparece otro, ya encendido, que devuelve al lugar de donde se salio.
 */
public final class PrimalPortal {
    /** El hueco de adentro del marco: 3 de ancho por 4 de alto. */
    private static final int INSIDE = 12;
    private static final BlockBehaviour.Properties STONE = BlockBehaviour.Properties.copy(Blocks.DEEPSLATE_BRICKS);

    public static final RegistryObject<Block> FRAME = ModBlocks.BLOCKS.register("primal_frame", () -> new Frame(STONE.lightLevel(state -> 4)));
    public static final RegistryObject<Block> PORTAL = ModBlocks.BLOCKS.register("primal_portal", () -> new Gate(BlockBehaviour.Properties.copy(Blocks.NETHER_PORTAL)));

    private PrimalPortal() {
    }

    /** Solo para que se carguen los registros de arriba. */
    public static void register() {
    }

    public static final class Frame extends Block {
        Frame(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack held = player.getItemInHand(hand);
            boolean flint = held.is(Items.FLINT_AND_STEEL);
            if (!flint && !held.is(Items.FIRE_CHARGE)) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (!light(level, pos)) {
                return InteractionResult.PASS;
            }
            level.playSound(null, pos, flint ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6F, 0.6F);
            if (flint) {
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            return InteractionResult.CONSUME;
        }
    }

    /** El velo de un portal; el de Tidal Ossuary (TidalPortal) cambia el marco, las particulas y adonde lleva. */
    public static class Gate extends Block {
        static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape ALONG_X = Block.box(0, 0, 6, 16, 16, 10), ALONG_Z = Block.box(6, 0, 0, 10, 16, 16);

        Gate(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
        }

        @Override
        public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
            boolean inPlane = side.getAxis().isVertical() || side.getAxis() == state.getValue(AXIS);
            return inPlane && !neighbor.is(this) && !isFrame(neighbor) ? Blocks.AIR.defaultBlockState() : state;
        }

        protected boolean isFrame(BlockState state) {
            return state.is(FRAME.get());
        }

        protected void cross(ServerPlayer player) {
            PrimalPortal.cross(player);
        }

        protected ParticleOptions mote() {
            return ParticleTypes.SPORE_BLOSSOM_AIR;
        }

        /** El de Entity vive adentro del portal hasta que sale: sin eso, al llegar volveria a cruzar. */
        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!(entity instanceof ServerPlayer player) || !player.isAlive()) {
                return;
            }
            if (!player.isOnPortalCooldown()) {
                // despues del tick: cambiando de dimension en medio del movimiento, el juego lo devuelve a las coordenadas viejas, adentro de la roca
                player.server.tell(new TickTask(player.server.getTickCount(), () -> cross(player)));
            }
            player.setPortalCooldown();
        }

        @Override
        public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
            return ItemStack.EMPTY;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(100) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.5F, false);
            }
            if (random.nextInt(3) == 0) {
                level.addParticle(mote(), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0, 0);
            }
        }
    }

    private static void cross(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD) {
            RealmGate.goHome(player);
            return;
        }
        if (RealmGate.descend(player)) {
            wayBack(player.serverLevel(), player.blockPosition());
        }
    }

    /** El portal de vuelta, cerca de donde se llega; si ya hay uno, ese. */
    private static void wayBack(ServerLevel level, BlockPos arrival) {
        for (BlockPos at : BlockPos.betweenClosed(arrival.offset(-10, -4, -10), arrival.offset(10, 8, 10))) {
            if (level.getBlockState(at).is(PORTAL.get())) {
                return;
            }
        }
        BlockPos floor = arrival.offset(0, -1, -5);
        build(level, floor, Direction.Axis.X);
        light(level, floor.above());
    }

    // ------------------------------------------------------------------ encender

    private static boolean light(Level level, BlockPos frame) {
        return light(level, frame, PORTAL.get(), state -> state.is(FRAME.get()), INSIDE, INSIDE) != null;
    }

    /** Llena de portal el hueco que rodea ese marco, si tiene entre least y most casillas. Devuelve una de las casillas, o null. */
    @Nullable
    static BlockPos light(Level level, BlockPos frame, Block portal, Predicate<BlockState> isFrame, int least, int most) {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            for (int i = 0; i < 9; i++) { // el hueco esta al lado o, desde una esquina del marco, en diagonal
                Set<BlockPos> hole = hole(level, at(frame, axis, i % 3 - 1, i / 3 - 1, 0), axis, isFrame, most);
                if (hole.size() >= least) {
                    BlockState gate = portal.defaultBlockState().setValue(Gate.AXIS, axis);
                    hole.forEach(at -> level.setBlock(at, gate, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
                    return hole.iterator().next();
                }
            }
        }
        return null;
    }

    private static Direction[] sides(Direction.Axis axis) {
        return new Direction[] {Direction.UP, Direction.DOWN, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE), Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)};
    }

    /** Las casillas vacias rodeadas de marco a las que se llega desde ahi; vacio si por algun lado se escapa. */
    private static Set<BlockPos> hole(Level level, BlockPos start, Direction.Axis axis, Predicate<BlockState> isFrame, int most) {
        Set<BlockPos> found = new HashSet<>();
        ArrayDeque<BlockPos> pending = new ArrayDeque<>(Set.of(start));
        while (!pending.isEmpty()) {
            BlockPos at = pending.poll();
            BlockState state = level.getBlockState(at);
            if (isFrame.test(state) || found.contains(at)) {
                continue;
            }
            if (!state.isAir() && !state.is(BlockTags.FIRE) && !state.is(Blocks.SCULK_VEIN) || found.size() == most) {
                return Set.of();
            }
            found.add(at);
            for (Direction side : sides(axis)) {
                pending.add(at.relative(side));
            }
        }
        return found;
    }

    // ------------------------------------------------------------------ levantar

    /** Lo levanta apagado sobre ese piso, si entra: lo que no sea roca o tierra de la zona no se toca. */
    static boolean raise(ServerLevel level, BlockPos floor, Direction.Axis axis) {
        for (int u = -3; u <= 3; u++) {
            for (int w = -2; w <= 2; w++) {
                for (int y = 1; y <= 7; y++) {
                    BlockPos at = at(floor, axis, u, y, w);
                    BlockState state = level.getBlockState(at);
                    if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.OVERWORLD_CARVER_REPLACEABLES) || level.isOutsideBuildHeight(at)) {
                        return false;
                    }
                }
            }
        }
        build(level, floor, axis);
        level.playSound(null, floor, SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, 1.5F, 0.7F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()), floor.getX() + 0.5, floor.getY() + 2, floor.getZ() + 0.5, 260, 2.2, 1.6, 2.2, 0.1);
        return true;
    }

    private static BlockPos at(BlockPos floor, Direction.Axis axis, int u, int y, int w) {
        return axis == Direction.Axis.X ? floor.offset(u, y, w) : floor.offset(w, y, u);
    }

    private static void build(ServerLevel level, BlockPos floor, Direction.Axis axis) {
        for (int u = -3; u <= 3; u++) {
            for (int w = -2; w <= 2; w++) {
                for (int y = 0; y <= 7; y++) {
                    BlockPos at = at(floor, axis, u, y, w);
                    if (y > 0) {
                        level.setBlock(at, piece(u, y, w), Block.UPDATE_ALL);
                    } else if (!level.getBlockState(at).isFaceSturdy(level, at, Direction.UP)) {
                        level.setBlock(at, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Block.UPDATE_ALL); // que no quede en el aire
                    }
                }
            }
        }
    }

    private static BlockState piece(int u, int y, int w) {
        int side = Math.abs(u), deep = Math.abs(w);
        if (deep == 0 && side <= 2 && y <= 6 && (side == 2 || y == 1 || y == 6)) {
            return FRAME.get().defaultBlockState();
        }
        if (y == 1) {
            return (deep == 2 ? side == 3 ? Blocks.AIR : Blocks.COBBLED_DEEPSLATE_SLAB : side == 3 ? Blocks.MOSSY_COBBLESTONE : Blocks.DEEPSLATE_TILES).defaultBlockState();
        }
        if (deep == 0 && (side == 3 && y == 2 || side == 2 && y == 7)) {
            return Blocks.POINTED_DRIPSTONE.defaultBlockState(); // colmillos a los costados y arriba
        }
        return Blocks.AIR.defaultBlockState();
    }
}
