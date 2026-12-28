// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** The start of the line for players: cocoa beans, sugar and milk go in here, and eggs come out of the {@link EggChuteBlock}. */
public class IngredientHopperBlock extends HorizontalDirectionalBlock implements EntityBlock {
	public IngredientHopperBlock(Properties props) {
		super(props);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new IngredientHopperBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		IngredientHopperBlockEntity.Ingredient what = stack.is(Items.COCOA_BEANS) ? IngredientHopperBlockEntity.Ingredient.COCOA
				: stack.is(Items.SUGAR) ? IngredientHopperBlockEntity.Ingredient.SUGAR
				: stack.is(Items.MILK_BUCKET) ? IngredientHopperBlockEntity.Ingredient.MILK : null;
		if (what == null || !(level.getBlockEntity(pos) instanceof IngredientHopperBlockEntity be)) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		EggChuteBlockEntity chute = be.chute();
		if (chute == null) {
			player.sendOverlayMessage(Component.translatable("message.easter.hopper.broken"));
			return InteractionResult.FAIL;
		}
		int count = Math.min(be.needs(what), stack.getCount());
		if (count <= 0) {
			return tell(be, player);
		}
		if (what == IngredientHopperBlockEntity.Ingredient.MILK) {
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
		} else {
			stack.consume(count, player);
		}
		level.playSound(null, pos, what == IngredientHopperBlockEntity.Ingredient.MILK ? SoundEvents.BUCKET_EMPTY : SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1, 1);
		if (be.add(what, count)) {
			chute.order(player, be.ticks());
			level.playSound(null, pos, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1, 1);
			player.sendOverlayMessage(Component.translatable("message.easter.hopper.started", EggChuteBlockEntity.BATCH, be.ticks() / 20));
			return InteractionResult.SUCCESS_SERVER;
		}
		return tell(be, player);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return level.isClientSide() || !(level.getBlockEntity(pos) instanceof IngredientHopperBlockEntity be) ? InteractionResult.SUCCESS : tell(be, player);
	}

	private static InteractionResult tell(IngredientHopperBlockEntity be, Player player) {
		player.sendOverlayMessage(Component.translatable("message.easter.hopper.needs", be.needs(IngredientHopperBlockEntity.Ingredient.COCOA),
				be.needs(IngredientHopperBlockEntity.Ingredient.SUGAR), be.needs(IngredientHopperBlockEntity.Ingredient.MILK)));
		return InteractionResult.SUCCESS_SERVER;
	}
}
