// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.hunt.HuntSignBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An egg the Easter Bunny has hidden, or a player has for a hunt. Clicking it either way picks it up; it glints now and then. */
public class HiddenEggBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = box(3, 0, 3, 13, 10, 13);

	public HiddenEggBlock(Properties props) {
		super(props);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE; // drawn by HiddenEggRenderer
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HiddenEggBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		find(level, pos, player);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		find(level, pos, player);
	}

	private static void find(Level world, BlockPos pos, Player who) {
		if (!(world instanceof ServerLevel level) || !(who instanceof ServerPlayer player) || player.isSpectator()
				|| !(level.getBlockEntity(pos) instanceof HiddenEggBlockEntity egg)) {
			return;
		}
		Component no = egg.refuses(player);
		if (no != null) {
			player.sendOverlayMessage(no);
			return;
		}
		ItemStack found = egg.egg();
		HuntSignBlockEntity hunt = egg.hunt();
		leave(level, pos, egg);
		player.getInventory().placeItemBackInInventory(found, Prediction.SERVER_ONLY);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0);
		if (egg.sign() == null) {
			EggHunt.found(level, player, egg);
		} else {
			level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1);
			if (hunt != null) {
				hunt.taken(player, pos);
			}
		}
	}

	/** Takes the egg away, leaving the plant it was in. */
	private static void leave(ServerLevel level, BlockPos pos, HiddenEggBlockEntity egg) {
		BlockState plant = egg.plant();
		level.setBlockAndUpdate(pos, plant != null && plant.canSurvive(level, pos) ? plant : Blocks.AIR.defaultBlockState());
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP) || level.getBlockState(pos.below()).is(BlockTags.LEAVES);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState now, RandomSource random) {
		if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
			ticks.scheduleTick(pos, this, 1);
		}
		return super.updateShape(state, level, ticks, pos, side, beside, now, random);
	}

	/** What it stood on has gone: it drops as an egg. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!canSurvive(state, level, pos)) {
			if (level.getBlockEntity(pos) instanceof HiddenEggBlockEntity egg) {
				popResource(level, pos, egg.egg());
			}
			level.removeBlock(pos, false);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(5) == 0) {
			level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.3 + random.nextDouble() * 0.4,
					pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.5, 0);
		}
	}
}
