// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.registry;

import dev.easter.Easter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;

/**
 * Chocolate to swim in (the river in the Warren's egg store). It's in the game's {@code water} tag, so it can be swum
 * in and rowed on, but it runs slower and not so far, and makes no more of itself.
 */
public final class ModFluids {
	private ModFluids() {}

	public static final FlowingFluid CHOCOLATE = Registry.register(BuiltInRegistries.FLUID, Easter.id("chocolate"), new Chocolate.Source());
	public static final FlowingFluid FLOWING_CHOCOLATE = Registry.register(BuiltInRegistries.FLUID, Easter.id("flowing_chocolate"), new Chocolate.Flowing());

	private abstract static class Chocolate extends WaterFluid {
		@Override
		public Fluid getFlowing() {
			return FLOWING_CHOCOLATE;
		}

		@Override
		public Fluid getSource() {
			return CHOCOLATE;
		}

		@Override
		public Item getBucket() {
			return ModItems.CHOCOLATE_BUCKET;
		}

		@Override
		public BlockState createLegacyBlock(FluidState state) {
			return ModBlocks.CHOCOLATE.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
		}

		@Override
		public boolean isSame(Fluid other) {
			return other == CHOCOLATE || other == FLOWING_CHOCOLATE;
		}

		@Override
		public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {}

		@Override
		public ParticleOptions getDripParticle() {
			return null;
		}

		@Override
		protected boolean canConvertToSource(ServerLevel level) {
			return false;
		}

		@Override
		public int getSlopeFindDistance(LevelReader level) {
			return 3;
		}

		@Override
		public int getDropOff(LevelReader level) {
			return 2;
		}

		@Override
		public int getTickDelay(LevelReader level) {
			return 12;
		}

		static final class Source extends Chocolate {
			@Override
			public int getAmount(FluidState state) {
				return 8;
			}

			@Override
			public boolean isSource(FluidState state) {
				return true;
			}
		}

		static final class Flowing extends Chocolate {
			@Override
			protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
				super.createFluidStateDefinition(builder);
				builder.add(LEVEL);
			}

			@Override
			public int getAmount(FluidState state) {
				return state.getValue(LEVEL);
			}

			@Override
			public boolean isSource(FluidState state) {
				return false;
			}
		}
	}

	public static void init() {}
}
