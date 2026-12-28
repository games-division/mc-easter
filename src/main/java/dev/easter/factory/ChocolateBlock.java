// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Melted chocolate: thick enough to stand on, but slow going. It bubbles. */
public class ChocolateBlock extends Block {
	private static final VoxelShape SHAPE = box(0, 0, 0, 16, 13, 16);

	public ChocolateBlock(Properties props) {
		super(props);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(4) == 0 && level.getBlockState(pos.above()).isAir()) {
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + random.nextDouble(), pos.getY() + 0.85, pos.getZ() + random.nextDouble(), 0, 0.1, 0);
			if (random.nextInt(12) == 0) {
				level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.5F, 0.5F + random.nextFloat() * 0.3F, false);
			}
		}
	}
}
