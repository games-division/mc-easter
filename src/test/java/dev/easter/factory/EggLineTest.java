// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EggLineTest {
	/** An egg goes from belt to belt without a jump, and stays the same egg. */
	@Test
	void eggsRideOn() {
		for (int gap : new int[] {1, 2}) {
			for (long start : new long[] {0, 12345, 9_000_000_000L}) {
				double time = start * 16.0 + 0.25;
				int along = 0;
				while (EggLine.on(time, along, gap) < 0) {
					along++;
				}
				long egg = EggLine.number(time, along, gap);
				double at = along + EggLine.on(time, along, gap);
				for (int tick = 1; tick < 1000; tick++) {
					double should = at + tick / 16.0;
					int belt = (int) Math.floor(should);
					assertEquals(should - belt, EggLine.on(time + tick, belt, gap), 1e-3);
					assertEquals(egg, EggLine.number(time + tick, belt, gap));
				}
			}
		}
	}

	@Test
	void restingHasNone() {
		assertEquals(-1, EggLine.on(500, 3, 0));
	}

	@Test
	void eachVatFillsItsOwn() {
		assertTrue(!EggLine.filled(EggLine.TRAY, 0) && EggLine.filled(EggLine.MILK, 0) && !EggLine.filled(EggLine.MILK, 1));
		assertTrue(EggLine.filled(EggLine.WHITE, 0) && EggLine.filled(EggLine.WHITE, 1) && EggLine.filled(EggLine.WHITE, 2));
		assertTrue(EggLine.foil(-7) >= 0 && EggLine.chocolate(-7) >= 0);
	}

	/** The chocolate falls, runs while the mould is under it, and stops; and the mould fills meanwhile. */
	@Test
	void itPoursOnlyWhileTheMouldIsUnderIt() {
		assertTrue(EggLine.pour(0.05)[0] == EggLine.pour(0.05)[1] && EggLine.pour(0.95)[0] == EggLine.pour(0.95)[1]);
		assertTrue(EggLine.pour(0.22)[0] > 0.1 && EggLine.pour(0.22)[1] == 1, "on its way down");
		assertTrue(EggLine.pour(0.5)[0] == 0 && EggLine.pour(0.5)[1] == 1, "running");
		assertTrue(EggLine.pour(0.78)[0] == 0 && EggLine.pour(0.78)[1] < 0.9, "the last of it");
		assertTrue(EggLine.fill(0.2) == 0 && EggLine.fill(0.5) == 0.5 && EggLine.fill(0.8) == 1);
	}

	/** The press is right over the mould whenever it's low, is down as the egg's made, and never jumps. */
	@Test
	void thePressFollowsTheMould() {
		for (int gap : new int[] {2, 3, 4}) {
			double[] last = EggLine.press(0, 3, gap);
			for (double time = 0; time < 200; time += 0.25) {
				double[] press = EggLine.press(time, 3, gap);
				double on = EggLine.on(time, 3, gap);
				assertTrue(press[1] == 0 || Math.abs(press[0] - (on - 0.5)) < 1e-9, "time " + time);
				assertTrue(Math.abs(press[0] - last[0]) < 0.07 && Math.abs(press[1] - last[1]) < 0.1, "time " + time);
				assertTrue(Math.abs(on - 0.5) > 0.1 || press[1] == 1, "time " + time);
				last = press;
			}
		}
		assertEquals(0, EggLine.press(77, 3, 0)[1]);
	}
}
