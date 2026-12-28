// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A heap of eggs, or a basket of them: which is only a matter of the model. Comes apart into an egg or two. */
public class EggHeapBlock extends Block {
	private static final VoxelShape SHAPE = box(1, 0, 1, 15, 11, 15);

	public EggHeapBlock(Properties props) {
		super(props);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		RandomSource random = params.getLevel().getRandom();
		return List.of(ModItems.wrapped(ModItems.CHOCOLATE_EGGS.get(random.nextInt(EggLine.CHOCOLATES)), random.nextInt(EggLine.FOILS), 1 + random.nextInt(2)));
	}
}
