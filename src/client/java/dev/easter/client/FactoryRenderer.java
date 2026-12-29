// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.easter.Easter;
import dev.easter.factory.EggLine;
import dev.easter.factory.FactoryBlockEntity;
import dev.easter.factory.MachineBlock;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The eggs riding on the belts, and what moves in the machines over them, all worked out from the time ({@link EggLine}). */
final class FactoryRenderer implements BlockEntityRenderer<FactoryBlockEntity, FactoryRenderer.State> {
	static final Identifier WHITE = Easter.id("textures/entity/white.png");
	/** How high the end of a nozzle is over the belt's floor, and the top of a mould, in pixels. */
	private static final float SPOUT = 20, MOULD = 9.7F;
	private static final int[] CHOCOLATE = {0x8A4F2C, 0x4A2819, 0xF6E7C6};

	enum Kind { BELT, PRESS, WRAPPER, PADDLE }

	static final class State extends BlockEntityRenderState {
		Kind kind = Kind.BELT;
		/** What's here, or 0 for nothing; which egg it is; and where, in pixels from the middle. */
		int load;
		long egg;
		float x, z;
		/** The way it's going, in degrees; and how far through its movement a machine is. */
		float turn, move;
		/** Under a spout, which chocolate it pours (or -1), and the ends of what's in the air, in pixels. */
		int spout = -1;
		/** The underside of the arm its nozzle hangs from, in pixels: a block higher in Warrens from before 0.9.1. */
		float arm;
		float low, high;
		/** Whether this is a press with a belt under it. */
		boolean stamps;
		/** How full the mould is, or -1 to go by what's on the belt. */
		float fill = -1;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public int getViewDistance() {
		return 112;
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true; // the paddles and press reach well outside their own block
	}

	@Override
	public void extractRenderState(FactoryBlockEntity be, State s, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderState.extractBase(be, s, crumbling);
		s.load = EggLine.NOTHING;
		s.move = 0;
		s.spout = -1;
		s.fill = -1;
		Level level = be.getLevel();
		if (level == null) {
			return;
		}
		BlockState state = be.getBlockState();
		double time = level.getGameTime() + (double) partialTick;
		int gap = EasterClient.mood.gap;
		double on = EggLine.on(time, be.along(), gap);
		if (state.is(ModBlocks.CONVEYOR)) {
			s.kind = Kind.BELT;
			s.spout = ModBlocks.STREAMS.indexOf(level.getBlockState(be.getBlockPos().above()).getBlock());
			s.low = s.high = SPOUT;
			s.arm = ModBlocks.STREAMS.contains(level.getBlockState(be.getBlockPos().above(2)).getBlock()) ? 48 : 32;
			if (on < 0 || be.load() == EggLine.NOTHING) {
				return;
			}
			Direction out = state.getValue(HorizontalDirectionalBlock.FACING), in = from(level, be.getBlockPos(), out), way = on < 0.5 ? in : out;
			s.load = on < 0.5 ? be.load() : be.after();
			s.egg = EggLine.number(time, be.along(), gap);
			s.x = (float) (on - 0.5) * 16 * way.getStepX();
			s.z = (float) (on - 0.5) * 16 * way.getStepZ();
			s.turn = -way.toYRot();
			if (s.spout >= 0 && EggLine.chocolate(s.egg) == s.spout) {
				double[] pour = EggLine.pour(on);
				s.low = (float) (MOULD + (SPOUT - MOULD) * pour[0]);
				s.high = (float) (MOULD + (SPOUT - MOULD) * pour[1]);
				s.fill = (float) EggLine.fill(on);
			}
			return;
		}
		s.kind = state.is(ModBlocks.EGG_PRESS) ? Kind.PRESS : state.is(ModBlocks.FOIL_WRAPPER) ? Kind.WRAPPER : Kind.PADDLE;
		s.turn = state.getValue(MachineBlock.AXIS) == Direction.Axis.X ? 0 : 90;
		boolean resting = gap == 0;
		s.move = switch (s.kind) {
			case PRESS -> (float) EggLine.press(time, be.along(), gap)[1];
			case WRAPPER -> resting ? 0 : (float) (time * 14 % 360);
			default -> resting ? 0 : (float) (time * 2.5 % 360);
		};
		BlockState belt = s.kind == Kind.PRESS ? level.getBlockState(be.getBlockPos().below(2)) : state;
		s.stamps = belt.is(ModBlocks.CONVEYOR);
		if (s.stamps) {
			Direction way = belt.getValue(HorizontalDirectionalBlock.FACING);
			float off = (float) EggLine.press(time, be.along(), gap)[0] * 16;
			s.x = off * way.getStepX();
			s.z = off * way.getStepZ();
		}
	}

	/** The way an egg is going as it comes onto this belt: round a corner if the only belt leading here is at the side. */
	private static Direction from(Level level, BlockPos pos, Direction out) {
		for (Direction in : new Direction[] {out, out.getClockWise(), out.getCounterClockWise()}) {
			BlockState behind = level.getBlockState(pos.relative(in.getOpposite()));
			if (behind.is(ModBlocks.CONVEYOR) && behind.getValue(HorizontalDirectionalBlock.FACING) == in) {
				return in;
			}
		}
		return out;
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		if (s.kind == Kind.BELT && s.load == EggLine.NOTHING && s.spout < 0) {
			return;
		}
		int light = s.lightCoords, load = s.load;
		long egg = s.egg;
		float move = s.move, low = s.low, high = s.high, arm = s.arm, fill = s.fill;
		pose.pushPose();
		pose.translate(0.5F, 0, 0.5F);
		pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
		switch (s.kind) {
			case BELT -> {
				if (s.spout >= 0) {
					int colour = CHOCOLATE[s.spout];
					collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> {
						Boxes b = new Boxes(p, to, light).colour(0xC9764F).round(0, 0, 2.6F, SPOUT + 2, arm)
								.colour(0xE8B08A).round(0, 0, 3.4F, SPOUT, SPOUT + 2).round(0, 0, 3.4F, arm - 1.5F, arm)
								.colour(colour).round(0, 0, 2.2F, SPOUT - 0.5F, SPOUT + 0.1F);
						if (high - low > 0.1F) {
							b.round(0, 0, 1.4F, low, high);
							if (low <= MOULD) {
								b.round(0, 0, 2.3F, MOULD, MOULD + 0.8F);
							}
						}
					});
				}
				if (load == EggLine.NOTHING) {
					break;
				}
				pose.translate(s.x, 8, s.z);
				pose.rotateDegrees(Axis.YP, s.turn);
				collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> load(new Boxes(p, to, light), load, egg, fill));
			}
			case PRESS -> {
				// A bell that comes down over the mould, on a ram that slides along a rail. Its edge is 6 pixels under this block, and goes down to the belt.
				float edge = s.stamps ? -6 - move * 18 : 2 - move * 8, x = s.stamps ? s.x : 0, z = s.stamps ? s.z : 0, turn = s.turn;
				pose.pushPose();
				pose.rotateDegrees(Axis.YP, turn);
				collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> new Boxes(p, to, light).colour(0x8E94A0).box(-15, 14, -1.6F, 15, 15.9F, 1.6F));
				pose.popPose();
				pose.translate(x, 0, z);
				collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> new Boxes(p, to, light)
						.colour(0xC9764F).box(-3, 11.5F, -3, 3, 14.5F, 3)
						.colour(0xD9D5DE).round(0, 0, 1.5F, edge + 11, 12)
						.colour(0xE8B08A).round(0, 0, 3.2F, edge + 10, edge + 11.5F)
						.colour(0xF7A8C4).box(-5.8F, edge + 1.5F, -5.8F, 5.8F, edge + 10, 5.8F)
						.colour(0xFFFFFF).box(-6.1F, edge, -6.1F, 6.1F, edge + 1.5F, 6.1F).box(-5.9F, edge + 5, -5.9F, 5.9F, edge + 6.5F, 5.9F));
			}
			case WRAPPER -> {
				pose.rotateDegrees(Axis.YP, s.turn);
				for (int side = -1; side <= 1; side += 2) {
					pose.pushPose();
					pose.translate(0, 0, side * 6.4F);
					pose.rotateDegrees(Axis.YP, side * move);
					int which = side;
					collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> {
						Boxes b = new Boxes(p, to, light).colour(0xD9D5DE).round(0, 0, 0.7F, -9, 14);
						for (int i = 0; i < 3; i++) {
							b.colour(ModItems.FOILS[which < 0 ? i : i + 3]).box(-1.7F, -8 + i * 3, -1.7F, 1.7F, -5.2F + i * 3, 1.7F);
						}
					});
					pose.popPose();
				}
			}
			case PADDLE -> {
				pose.rotateDegrees(Axis.YP, move);
				collector.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, to) -> new Boxes(p, to, light)
						.colour(0xC9764F).round(0, 0, 1.3F, -38, 11)
						.colour(0xE8B08A).box(-19, -37, -1, 19, -31, 1).box(-1, -36.9F, -19, 1, -31.1F, 19));
			}
		}
		pose.popPose();
	}

	/** A plain egg, 7.6 pixels high. */
	static Boxes egg(Boxes b, int colour) {
		return b.colour(colour).round(0, 0, 2.2F, 0, 0.8F).round(0, 0, 3.2F, 0.8F, 4.6F).round(0, 0, 2.6F, 4.6F, 6.4F).round(0, 0, 1.6F, 6.4F, 7.6F);
	}

	private static void load(Boxes b, int load, long number, float fill) {
		int kind = EggLine.chocolate(number), chocolate = CHOCOLATE[kind], foil = ModItems.FOILS[EggLine.foil(number)];
		if (load < EggLine.EGG) {
			// A tin mould for half an egg, and the chocolate in it once it's been under the right vat.
			b.colour(0xBFC4CE).box(-4.5F, 0, -5, 4.5F, 1.6F, 5).colour(0x8E94A0).box(-3.2F, 1.55F, -3.8F, 3.2F, 1.7F, 3.8F);
			float full = fill >= 0 ? fill : EggLine.filled(load, kind) ? 1 : 0;
			if (full > 0) {
				float wide = 0.4F + 0.6F * full; // it spreads, then heaps up
				b.colour(chocolate).box(-3 * wide, 1.6F, -3.6F * wide, 3 * wide, 1.75F + 0.65F * full, 3.6F * wide);
				if (full > 0.6F) {
					b.box(-2, 1.75F + 0.65F * full, -2.5F, 2, 1.75F + 1.15F * full, 2.5F);
				}
			}
			return;
		}
		if (load == EggLine.BASKET) {
			b.colour(0xB98A54).box(-5, 0, -4, 5, 4, 4).colour(0x9C6F3F).box(-5.4F, 3.4F, -4.4F, 5.4F, 4.4F, 4.4F);
			b.colour(0x9C6F3F).box(-5.2F, 4.4F, -0.6F, -4.4F, 9.5F, 0.6F).box(4.4F, 4.4F, -0.6F, 5.2F, 9.5F, 0.6F).box(-4.4F, 8.7F, -0.6F, 4.4F, 9.5F, 0.6F);
			for (int i = 0; i < 3; i++) {
				b.colour(ModItems.FOILS[(int) Math.floorMod(number + i * 2, (long) ModItems.FOILS.length)]).round(-2.8F + i * 2.8F, i == 1 ? -1.3F : 1, 1.8F, 3, 6.4F).round(-2.8F + i * 2.8F, i == 1 ? -1.3F : 1, 1.1F, 6.4F, 7.2F);
			}
			b.colour(foil).box(-1.6F, 1, 4, 1.6F, 3, 4.6F);
			return;
		}
		boolean wrapped = load == EggLine.FOIL;
		egg(b, wrapped ? foil : chocolate);
		int icing = wrapped ? 0xFFFFFF : foil;
		if (wrapped || load >= EggLine.BANDS) {
			b.colour(icing).round(0, 0, 3.35F, 2.2F, 3.2F);
		}
		if (load == EggLine.PAINTED) {
			b.colour(kind == 2 ? 0xF78FB3 : 0xFFFFFF).round(0, 0, 2.75F, 5, 5.6F).round(0, 0, 3.32F, 1.1F, 1.6F);
		}
	}
}
