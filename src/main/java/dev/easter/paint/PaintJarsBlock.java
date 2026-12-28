// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import dev.easter.bunny.StudioBlock;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Jars of paint and brushes. Click them with an egg to paint it. */
public class PaintJarsBlock extends StudioBlock {
	/** Opens the painting screen on the player's own game. Set by the client. */
	public static BiConsumer<BlockPos, InteractionHand> screen = (pos, hand) -> {};

	public PaintJarsBlock(Properties props) {
		super(props, 12, 9);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (EggPainting.start(stack) == null) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide()) {
			screen.accept(pos, hand);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty() || EggPainting.start(player.getOffhandItem()) != null) {
			return InteractionResult.PASS; // so that things can be put down beside them, and the other hand has its turn
		}
		if (!level.isClientSide()) {
			player.sendOverlayMessage(Component.translatable("message.easter.paint.how"));
		}
		return InteractionResult.SUCCESS;
	}
}
