// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.gift;

import dev.easter.Claims;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A big, hollow chocolate egg (DESIGN section 4). Click it with something to hide that inside, pick it up and give it
 * to someone; they put it down and tap it three times to crack it open. Broken, it keeps what's in it.
 */
public class HollowEggBlock extends Block implements EntityBlock {
	private static final VoxelShape SHAPE = box(3, 0, 3, 13, 14, 13);
	/** What the shell comes to, in mini eggs. */
	private static final int PIECES = 4;

	public HollowEggBlock(Properties props) {
		super(props);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HollowEggBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof HollowEggBlockEntity egg) || egg.full()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level.isClientSide() || !Claims.mayBuild(player, level, pos)) {
			return InteractionResult.SUCCESS;
		}
		if (!EggGift.fits(stack)) {
			say(player, Component.translatable("message.easter.gift.no"));
			return InteractionResult.SUCCESS;
		}
		egg.fill(new EggGift(ItemStackTemplate.fromNonEmptyStack(stack), player.getGameProfile().name()), level.getGameTime());
		player.setItemInHand(hand, ItemStack.EMPTY);
		level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.4F);
		say(player, Component.translatable("message.easter.gift.hidden"));
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof HollowEggBlockEntity egg)) {
			return InteractionResult.SUCCESS;
		}
		EggGift gift = egg.gift();
		if (gift == null) {
			say(player, Component.translatable("message.easter.gift.how"));
			return InteractionResult.SUCCESS;
		}
		if (egg.stillFilling(level.getGameTime()) || !Claims.mayBuild(player, level, pos)) {
			return InteractionResult.SUCCESS;
		}
		boolean open = egg.crack();
		ItemStack pieces = new ItemStack(ModItems.MINI_EGG, PIECES);
		pieces.set(DataComponents.DYED_COLOR, new DyedItemColor(egg.foil()));
		level.playSound(null, pos, open ? SoundEvents.TURTLE_EGG_BREAK : SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 1, open ? 0.8F : 0.9F + egg.cracks() * 0.15F);
		server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ModBlocks.MILK_CHOCOLATE.asItem()), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, open ? 40 : 8, 0.25, 0.3, 0.25, 0.08);
		if (open) {
			level.removeBlock(pos, false);
			popResource(level, pos, gift.thing().create());
			popResource(level, pos, pieces);
			level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5F, 1.5F);
			server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0);
			if (!gift.from().isEmpty()) {
				say(player, Component.translatable("message.easter.gift.from", gift.from()));
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static void say(Player player, Component message) {
		if (player instanceof ServerPlayer server) {
			server.sendOverlayMessage(message);
		}
	}

	/** In Creative nothing drops, so what's inside would be lost: it drops as a shulker box does. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.preventsBlockDrops() && level.getBlockEntity(pos) instanceof HollowEggBlockEntity egg && egg.full()) {
			popResource(level, pos, asItem(egg));
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	private ItemStack asItem(HollowEggBlockEntity egg) {
		ItemStack stack = new ItemStack(this);
		stack.applyComponents(egg.collectComponents());
		return stack;
	}

	/** A copy has the same foil, and nothing inside. */
	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean everything) {
		ItemStack stack = super.getCloneItemStack(level, pos, state, everything);
		if (level.getBlockEntity(pos) instanceof HollowEggBlockEntity egg) {
			stack.set(DataComponents.DYED_COLOR, new DyedItemColor(egg.foil()));
		}
		return stack;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos from, BlockState now, RandomSource random) {
		return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, side, from, now, random);
	}
}
