// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La mesa de nivel 4: un pedestal con anillos y un cristal encendido adentro. Modelo: tools/block_models/tier4_crafting_table.bbmodel. */
public class ArcaneTable extends ModCrafting.RiggedTable {
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15), box(4, 3, 4, 12, 10, 12), box(0, 10, 0, 16, 14, 16));

    public ArcaneTable() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(6.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 11).noOcclusion(), TableRig.TIER4, 4);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double turn = random.nextDouble() * Math.PI * 2.0;
        level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.WITCH, pos.getX() + 0.5 + Math.cos(turn) * 0.35, pos.getY() + 1.0 + random.nextDouble() * 0.2, pos.getZ() + 0.5 + Math.sin(turn) * 0.35, 0.0, 0.02, 0.0);
    }
}
