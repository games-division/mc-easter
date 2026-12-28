// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Something small standing on the Easter Bunny's desk. Which way round it is, and its colours, are only a matter of the model. */
public class StudioBlock extends Block {
	private final VoxelShape shape;

	public StudioBlock(Properties props, double wide, double high) {
		super(props);
		shape = box(8 - wide / 2, 0, 8 - wide / 2, 8 + wide / 2, high, 8 + wide / 2);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}
}
