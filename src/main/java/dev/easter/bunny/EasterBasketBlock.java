// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.Claims;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * An Easter basket (DESIGN section 3). Left out empty, the Easter Bunny fills it; with a carrot in it, he leaves
 * something better. Click with a carrot or an egg to put it in, and with an empty hand to take everything out.
 */
public class EasterBasketBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = box(2, 0, 2, 14, 8, 14);

	public EasterBasketBlock(Properties props) {
		super(props);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EasterBasketBlockEntity(pos, state);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		if (by instanceof Player player && level.getBlockEntity(pos) instanceof EasterBasketBlockEntity basket) {
			basket.placedBy(player.getUUID(), level.getGameTime());
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!stack.is(Items.CARROT) && !stack.is(ModItems.GOLDEN_EGG) && !stack.is(ModBlocks.HAND_PAINTED_EGG.asItem()) && !ModItems.CHOCOLATE_EGGS.contains(stack.getItem())) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide() && Claims.mayBuild(player, level, pos) && level.getBlockEntity(pos) instanceof EasterBasketBlockEntity basket
				&& basket.put(stack.copyWithCount(1))) {
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof EasterBasketBlockEntity basket && (basket.carrot() || !basket.things().isEmpty())
				&& Claims.mayBuild(player, level, pos)) {
			basket.empty(level.getGameTime()).forEach(stack -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1);
		}
		return InteractionResult.SUCCESS;
	}
}
