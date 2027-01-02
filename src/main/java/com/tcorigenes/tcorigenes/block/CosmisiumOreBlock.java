// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** Un pedazo de cielo: de cada cara que da al aire se le escapa polvo azul y violeta y, cada tanto, una estrella. */
public class CosmisiumOreBlock extends DropExperienceBlock {
    private static final DustParticleOptions[] DUST = {new DustParticleOptions(new Vector3f(0.58F, 0.26F, 0.95F), 0.8F), new DustParticleOptions(new Vector3f(0.20F, 0.48F, 1.0F), 0.8F),
            new DustParticleOptions(new Vector3f(0.78F, 0.86F, 1.0F), 0.5F)};

    public CosmisiumOreBlock(Properties properties, UniformInt experience) {
        super(properties, experience);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction side = Direction.getRandom(random);
        BlockPos front = pos.relative(side);
        if (level.getBlockState(front).isSolidRender(level, front)) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            double x = at(pos.getX(), side.getStepX(), random), y = at(pos.getY(), side.getStepY(), random), z = at(pos.getZ(), side.getStepZ(), random);
            level.addParticle(DUST[random.nextInt(DUST.length)], x, y, z, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.END_ROD, at(pos.getX(), side.getStepX(), random), at(pos.getY(), side.getStepY(), random), at(pos.getZ(), side.getStepZ(), random),
                    side.getStepX() * 0.01, 0.012, side.getStepZ() * 0.01);
        }
    }

    private static double at(int corner, int out, RandomSource random) {
        return corner + (out == 0 ? random.nextDouble() : 0.5 + 0.56 * out);
    }
}
