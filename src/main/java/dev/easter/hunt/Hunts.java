// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.hunt;

import dev.easter.Claims;
import dev.easter.Easter;
import dev.easter.bunny.HiddenEggBlockEntity;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Egg hunts that players set up (DESIGN section 8). Near a hunt sign, sneaking and clicking with an egg hides it; when
 * the sign's bell is rung everyone looks for them.
 */
public final class Hunts {
	private Hunts() {}

	/** Plants an egg can be hidden in. The plant is still there afterwards. */
	private static final TagKey<Block> HIDES_EGGS = TagKey.create(Registries.BLOCK, Easter.id("hides_eggs"));
	/** The signs with a hunt on. */
	private static final Set<HuntSignBlockEntity> ON = new HashSet<>();

	public static void init() {
		HuntPayload.init();
		UseBlockCallback.EVENT.register(Hunts::use);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ON.clear());
	}

	static void on(HuntSignBlockEntity sign, boolean on) {
		if (on) {
			ON.add(sign);
		} else {
			ON.remove(sign);
		}
	}

	/** Whether there's a hunt on here. */
	public static boolean on(Level level, BlockPos pos) {
		for (HuntSignBlockEntity sign : ON) {
			if (sign.getLevel() == level && sign.covers(pos)) {
				return true;
			}
		}
		return false;
	}

	/** What can be hidden. */
	private static boolean egg(ItemStack stack) {
		return stack.is(ModItems.GOLDEN_EGG) || stack.is(ModBlocks.HAND_PAINTED_EGG.asItem()) || ModItems.CHOCOLATE_EGGS.contains(stack.getItem());
	}

	/** The nearest hunt sign whose hunt takes in this place. */
	private static @Nullable HuntSignBlockEntity sign(Level level, BlockPos pos) {
		int far = HuntSignBlockEntity.RADII.getLast();
		HuntSignBlockEntity best = null;
		for (int x = (pos.getX() - far) >> 4; x <= (pos.getX() + far) >> 4; x++) {
			for (int z = (pos.getZ() - far) >> 4; z <= (pos.getZ() + far) >> 4; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be instanceof HuntSignBlockEntity sign && sign.covers(pos) && (best == null || be.getBlockPos().distSqr(pos) < best.getBlockPos().distSqr(pos))) {
						best = sign;
					}
				}
			}
		}
		return best;
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (!player.isSecondaryUseActive() || player.isSpectator() || !egg(stack)) {
			return InteractionResult.PASS;
		}
		HuntSignBlockEntity sign = sign(level, hit.getBlockPos());
		if (sign == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			String no = hide(player, server, sign, stack, hit);
			if (no != null) {
				player.sendOverlayMessage(Component.translatable("message.easter.hunt." + no));
			}
		}
		return InteractionResult.SUCCESS; // on the client too, or it would start eating
	}

	/** Hides one egg where the player's pointing. Returns why not, if it can't. */
	private static @Nullable String hide(Player player, ServerLevel level, HuntSignBlockEntity sign, ItemStack stack, BlockHitResult hit) {
		if (sign.phase() == HuntSignBlockEntity.Phase.ON) {
			return "hide.on";
		}
		BlockPos pos = level.getBlockState(hit.getBlockPos()).is(HIDES_EGGS) ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
		BlockState there = level.getBlockState(pos);
		BlockState egg = ModBlocks.HIDDEN_EGG.defaultBlockState();
		if (!sign.covers(pos) || !there.isAir() && !there.is(HIDES_EGGS) || !egg.canSurvive(level, pos)) {
			return "hide.nowhere";
		}
		if (!Claims.mayBuild(player, level, pos)) {
			return "hide.claimed";
		}
		level.setBlock(pos, egg, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		if (level.getBlockEntity(pos) instanceof HiddenEggBlockEntity hidden) {
			hidden.hide(stack.copyWithCount(1), there.isAir() ? null : there, sign.getBlockPos(), player.getUUID(), player.getGameProfile().name());
			level.sendBlockUpdated(pos, egg, egg, Block.UPDATE_CLIENTS);
		}
		stack.consume(1, player);
		level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
		player.sendOverlayMessage(Component.translatable("message.easter.hunt.hidden", sign.hidden(pos)));
		return null;
	}
}
