// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where a player's own eggs come out, at the end of the line. */
public class EggChuteBlock extends HorizontalDirectionalBlock implements EntityBlock {
	private static final VoxelShape SHAPE = box(0, 0, 0, 16, 12, 16);

	public EggChuteBlock(Properties props) {
		super(props);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EggChuteBlockEntity(pos, state);
	}

	/** A batch has come in: a bell, and a word to whoever it belongs to. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof EggChuteBlockEntity be) {
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2, 1.4F);
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.4, 0.3, 0.4, 0);
			be.arrivals(level.getGameTime()).forEach(id -> {
				Player owner = level.getPlayerByUUID(id);
				if (owner != null) {
					owner.sendOverlayMessage(Component.translatable("message.easter.chute.ready"));
				}
			});
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof EggChuteBlockEntity be)) {
			return InteractionResult.SUCCESS;
		}
		long now = level.getGameTime(), wait = be.waits(player, now);
		if (wait == 0) {
			int eggs = be.collect(player, now);
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1);
			player.sendOverlayMessage(Component.translatable("message.easter.chute.collected", eggs));
		} else {
			player.sendOverlayMessage(wait < 0 ? Component.translatable("message.easter.chute.empty") : Component.translatable("message.easter.chute.wait", wait / 20 + 1));
		}
		return InteractionResult.SUCCESS_SERVER;
	}
}
