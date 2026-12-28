// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.calendar.EasterDate;
import dev.easter.hunt.Hunts;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Baby chickens over the four days of Easter (DESIGN section 7): they follow anyone with an Easter basket in either
 * hand and, now and then, scratch up a mini egg for them. When there's an egg nearby that the Easter Bunny hid for that
 * player, they run to it and peck at the spot until it's found.
 */
public final class EasterChicks {
	private EasterChicks() {}

	/** How long a chick follows a basket between finds, in ticks: from this, to twice this. */
	private static final int BETWEEN = 100 * 20;
	/** How near its basket has to be for it to look. */
	private static final double NEAR = 8;

	public static void teach(Chicken chicken, GoalSelector goals) {
		goals.addGoal(2, new FindGoal(chicken));
		goals.addGoal(2, new ScratchGoal(chicken));
		goals.addGoal(3, new TemptGoal(chicken, 1.2, EasterChicks::basket, false) {
			@Override
			public boolean canUse() {
				return eager(chicken) && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return eager(chicken) && super.canContinueToUse();
			}
		});
	}

	private static boolean atEaster(Chicken chicken) {
		return chicken.isBaby() && EasterDate.day() != EasterDate.Day.NONE;
	}

	/** Whether it goes after baskets and hidden eggs: at Easter, and wherever there's a hunt on. */
	private static boolean eager(Chicken chicken) {
		return chicken.isBaby() && (EasterDate.day() != EasterDate.Day.NONE || Hunts.on(chicken.level(), chicken.blockPosition()));
	}

	private static boolean basket(ItemStack stack) {
		return stack.is(ModBlocks.EASTER_BASKET.asItem());
	}

	/** The nearest player with a basket in their hand, this near. */
	private static @Nullable Player leader(Chicken chick, double near) {
		Player best = null;
		for (Player player : chick.level().players()) {
			if (!player.isSpectator() && player.distanceToSqr(chick) < near * near && (basket(player.getMainHandItem()) || basket(player.getOffhandItem()))
					&& (best == null || player.distanceToSqr(chick) < best.distanceToSqr(chick))) {
				best = player;
			}
		}
		return best;
	}

	/** One tick of pecking at the ground there: its head goes up and down, and bits fly. */
	private static void peck(Chicken chick, ServerLevel level, int tick, double x, double z) {
		boolean down = tick / 5 % 2 == 0;
		chick.getLookControl().setLookAt(x, chick.getY() + (down ? -0.3 : 0.4), z, 40, 80);
		if (tick % 10 == 0) {
			BlockPos under = chick.getOnPos();
			BlockState ground = level.getBlockState(under);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), chick.getX(), under.getY() + 1.05, chick.getZ(), 6, 0.15, 0.05, 0.15, 0.05);
			chick.playSound(ground.getSoundType().getHitSound(), 0.4F, 1.4F);
		}
	}

	/** Runs to an egg hidden for whoever it's following, and pecks beside it, cheeping, until they've found it or it loses interest. */
	private static final class FindGoal extends Goal {
		/** How far off it notices one, and how far it will go from its player. */
		private static final int SMELLS = 10, STRAYS = 16;
		private static final int PATIENCE = 10 * 20, PECKING = 20 * 20, IGNORES = 60 * 20;
		private final Chicken chick;
		private @Nullable BlockPos egg;
		private int look, going, pecking;
		/** One it's given up on, and until when. */
		private @Nullable BlockPos bored;
		private long boredUntil;

		FindGoal(Chicken chick) {
			this.chick = chick;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!eager(chick) || --look > 0) {
				return false;
			}
			look = reducedTickDelay(20);
			Player leader = leader(chick, NEAR);
			egg = leader == null ? null : nearest(leader);
			return egg != null;
		}

		private @Nullable BlockPos nearest(Player leader) {
			BlockPos here = chick.blockPosition(), best = null;
			for (int x = (here.getX() - SMELLS) >> 4; x <= (here.getX() + SMELLS) >> 4; x++) {
				for (int z = (here.getZ() - SMELLS) >> 4; z <= (here.getZ() + SMELLS) >> 4; z++) {
					LevelChunk chunk = chick.level() instanceof ServerLevel level ? level.getChunkSource().getChunkNow(x, z) : null;
					if (chunk == null) {
						continue;
					}
					for (BlockEntity be : chunk.getBlockEntities().values()) {
						BlockPos at = be.getBlockPos();
						if (be instanceof HiddenEggBlockEntity hidden && at.distSqr(here) <= SMELLS * SMELLS && hidden.refuses(leader) == null
								&& !(at.equals(bored) && chick.level().getGameTime() < boredUntil) && (best == null || at.distSqr(here) < best.distSqr(here))) {
							best = at;
						}
					}
				}
			}
			return best;
		}

		@Override
		public boolean canContinueToUse() {
			return egg != null && eager(chick) && going > 0 && pecking > 0 && chick.level().getBlockState(egg).is(ModBlocks.HIDDEN_EGG) && leader(chick, STRAYS) != null;
		}

		@Override
		public void start() {
			going = PATIENCE;
			pecking = PECKING;
			chick.playAmbientSound();
		}

		@Override
		public void stop() {
			if (going <= 0 || pecking <= 0) {
				bored = egg;
				boredUntil = chick.level().getGameTime() + IGNORES;
			}
			egg = null;
			chick.getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (egg == null || !(chick.level() instanceof ServerLevel level)) {
				return;
			}
			double x = egg.getX() + 0.5, z = egg.getZ() + 0.5;
			boolean there = Math.abs(chick.getY() - egg.getY()) < 1.5 && chick.distanceToSqr(x, chick.getY(), z) < 1.2;
			if (!there) {
				going--;
				if (chick.getNavigation().isDone()) {
					chick.getNavigation().moveTo(x, egg.getY(), z, 1.6);
				}
				return;
			}
			chick.getNavigation().stop();
			peck(chick, level, pecking--, x, z);
			if (pecking % 24 == 0) {
				chick.playAmbientSound();
				level.sendParticles(ParticleTypes.NOTE, x, egg.getY() + 0.9, z, 1, 0.2, 0.1, 0.2, 1);
			}
		}
	}

	private static final class ScratchGoal extends Goal {
		private static final int SCRATCHING = 40;
		private final Chicken chick;
		private int wait = -1, left;

		ScratchGoal(Chicken chick) {
			this.chick = chick;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		private BlockState ground() {
			return chick.level().getBlockState(chick.getOnPos());
		}

		private boolean canScratch() {
			return chick.onGround() && ground().is(BlockTags.MINEABLE_WITH_SHOVEL);
		}

		@Override
		public boolean canUse() {
			if (!atEaster(chick) || leader(chick, NEAR) == null) {
				return false;
			}
			if (wait < 0) {
				wait = reducedTickDelay(BETWEEN + chick.getRandom().nextInt(BETWEEN));
			}
			wait = Math.max(0, wait - 1);
			return wait == 0 && canScratch();
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && atEaster(chick) && canScratch();
		}

		@Override
		public void start() {
			left = SCRATCHING;
			chick.getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (!(chick.level() instanceof ServerLevel level)) {
				return;
			}
			double ahead = Math.toRadians(chick.yBodyRot);
			peck(chick, level, left, chick.getX() - Math.sin(ahead) * 0.6, chick.getZ() + Math.cos(ahead) * 0.6);
			if (--left == 0) {
				wait = -1;
				chick.spawnAtLocation(level, ModItems.wrapped(ModItems.MINI_EGG, chick.getRandom().nextInt(ModItems.FOILS.length), 1));
				chick.playSound(SoundEvents.CHICKEN_EGG, 0.6F, 1.8F);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, chick.getX(), chick.getY() + 0.4, chick.getZ(), 5, 0.25, 0.2, 0.25, 0);
			}
		}
	}
}
