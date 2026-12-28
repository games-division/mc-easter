// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A belt, half a block high. It carries along whatever stands on it: items, animals and players. */
public class ConveyorBlock extends HorizontalDirectionalBlock implements EntityBlock {
	private static final VoxelShape SHAPE = box(0, 0, 0, 16, 8, 16);
	private static final double SPEED = 1.0 / EggLine.TICKS_PER_BLOCK;

	public ConveyorBlock(Properties props) {
		super(props);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new FactoryBlockEntity(pos, state);
	}

	@Override
	public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
		super.stepOn(level, pos, state, entity);
		if (entity.isShiftKeyDown() || entity instanceof WorkerRabbit) {
			return;
		}
		Direction way = state.getValue(FACING);
		Vec3 going = entity.getDeltaMovement();
		double x = going.x, z = going.z;
		boolean item = entity instanceof ItemEntity;
		if (way.getStepX() != 0) {
			x = push(x, way.getStepX());
			z = item ? (pos.getZ() + 0.5 - entity.getZ()) * 0.2 : z;
		} else {
			z = push(z, way.getStepZ());
			x = item ? (pos.getX() + 0.5 - entity.getX()) * 0.2 : x;
		}
		entity.setDeltaMovement(x, going.y, z);
		entity.needsSync = true;
	}

	/** Brings it up to the belt's speed, but never slows it down. */
	private static double push(double now, int way) {
		return now * way < SPEED ? SPEED * way : now;
	}
}
