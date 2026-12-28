// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.easter.registry.ModBlocks;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FactoryPlanTest {
	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static BlockState at(BlockPos pos) {
		FactoryPlan.Cell cell = FactoryPlan.PLAN.cells.get(pos);
		return cell == null ? null : cell.state();
	}

	private static boolean open(BlockPos pos) {
		BlockState state = at(pos);
		return state == null || state.getCollisionShape(EmptyBlockGetter.INSTANCE, pos).isEmpty();
	}

	/** One unbroken line, each belt leading onto the next, with what's on it carried over, and room above it for an egg. */
	@Test
	void theLineIsWhole() {
		Map<Integer, BlockPos> line = new TreeMap<>();
		FactoryPlan.PLAN.cells.forEach((pos, cell) -> {
			if (cell.state().is(ModBlocks.CONVEYOR)) {
				line.put(cell.along(), pos);
			}
		});
		assertEquals(FactoryPlan.PLAN.length, line.size());
		for (int i = 0; i < line.size(); i++) {
			BlockPos pos = line.get(i);
			assertTrue(open(pos.above()), "blocked above " + pos + ": " + at(pos.above()));
			if (i + 1 < line.size()) {
				Direction way = at(pos).getValue(HorizontalDirectionalBlock.FACING);
				assertEquals(pos.relative(way), line.get(i + 1));
				assertEquals(FactoryPlan.PLAN.cells.get(pos).after(), FactoryPlan.PLAN.cells.get(line.get(i + 1)).load());
			}
		}
		assertEquals(EggLine.BASKET, FactoryPlan.PLAN.cells.get(line.get(line.size() - 1)).after());
	}

	/** Every rabbit has room to stand and something under it, and the hopper and basket can be reached. */
	@Test
	void everyoneHasRoom() {
		for (FactoryPlan.Post post : FactoryPlan.PLAN.posts) {
			BlockPos feet = new BlockPos(post.x(), post.y(), post.z());
			assertTrue(at(feet) == null && at(feet.above()) == null, "in the way of " + post);
			if (post.y() > 1) {
				assertTrue(!open(feet.below()), "nothing under " + post);
			}
		}
		assertTrue(open(FactoryPlan.PLAN.hopper.above()) && open(FactoryPlan.PLAN.hopper.north()));
		assertTrue(open(FactoryPlan.PLAN.bunny) && open(FactoryPlan.PLAN.bunny.above()));
		assertTrue(open(FactoryPlan.PLAN.chute.above()) && open(FactoryPlan.PLAN.chute.east()));
	}

	/** Each spout is over the belt where its own chocolate goes on, with nothing between them. */
	@Test
	void eachSpoutIsOverItsBelt() {
		int spouts = 0;
		for (Map.Entry<BlockPos, FactoryPlan.Cell> e : FactoryPlan.PLAN.cells.entrySet()) {
			int which = e.getValue().state().is(ModBlocks.CONVEYOR) && at(e.getKey().above()) != null ? ModBlocks.STREAMS.indexOf(at(e.getKey().above()).getBlock()) : -1;
			if (which >= 0) {
				spouts++;
				assertEquals(EggLine.MILK + which, e.getValue().after());
				assertEquals(e.getValue().after() - 1, e.getValue().load());
			}
		}
		assertEquals(3, spouts);
	}

	/** In at the front door, up the stairs, and to the desk, with nothing more than a step. */
	@Test
	void heCanGetToHisDesk() {
		BlockPos start = new BlockPos(-59, 1, 9);
		java.util.Set<BlockPos> been = new java.util.HashSet<>(java.util.List.of(start));
		java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>(been);
		while (!todo.isEmpty()) {
			BlockPos from = todo.poll();
			for (Direction way : Direction.Plane.HORIZONTAL) {
				for (int up = -1; up <= 1; up++) {
					BlockPos to = from.relative(way).above(up);
					boolean over = up == 0 || clear(up > 0 ? from.above(2) : to.above(2));
					if (to.getY() > 0 && Math.abs(to.getX() + 59) < 7 && to.getZ() < 10 && to.getZ() > -4 && over && clear(to) && clear(to.above())
							&& (to.getY() == 1 || !clear(to.below())) && been.add(to)) {
						todo.add(to);
					}
				}
			}
		}
		assertTrue(been.contains(FactoryPlan.PLAN.studio), "reached " + been);
		assertTrue(at(FactoryPlan.PLAN.desk) != null && at(FactoryPlan.PLAN.lectern) != null);
	}

	private static boolean clear(BlockPos pos) {
		return open(pos) || at(pos).getBlock() instanceof net.minecraft.world.level.block.DoorBlock || at(pos).getBlock() instanceof net.minecraft.world.level.block.CarpetBlock;
	}
}
