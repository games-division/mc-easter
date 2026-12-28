// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.easter.paint.EggCanvas.Stamp;
import dev.easter.paint.EggCanvas.Tool;
import org.junit.jupiter.api.Test;

class EggCanvasTest {
	private final EggCanvas egg = new EggCanvas(EggArt.BLANK.cells());

	private long count(char c) {
		return egg.cells().chars().filter(x -> x == c).count();
	}

	@Test
	void goesOnRoundTheEggButNotOverTheEnds() {
		egg.paint(0, 0, Tool.BIG_BRUSH, Stamp.HEART, 1, 'a');
		assertEquals(6, count('a'));
		assertEquals('a', egg.at(EggArt.ROUND - 1, 1));
		assertTrue(EggArt.valid(egg.cells()));
	}

	@Test
	void repeatsEvenly() {
		egg.paint(3, 5, Tool.BRUSH, Stamp.HEART, 4, 'b');
		for (int x : new int[] {3, 11, 19, 27}) {
			assertEquals('b', egg.at(x, 5));
		}
		assertEquals(4, count('b'));
	}

	@Test
	void fillStopsAtARingAndMeetsItselfRoundTheBack() {
		egg.paint(0, 6, Tool.RING, Stamp.HEART, 1, 'c');
		egg.paint(16, 2, Tool.FILL, Stamp.HEART, 1, 'd');
		assertEquals(EggArt.ROUND, count('c'));
		assertEquals(6 * EggArt.ROUND, count('d'));
		assertEquals(EggArt.BARE, egg.at(16, 7));
	}

	@Test
	void patternsThatGoRoundJoinUp() {
		for (Stamp stamp : Stamp.values()) {
			for (String row : stamp.rows) {
				assertEquals(stamp.rows[0].length(), row.length(), stamp.name());
			}
			assertTrue(!stamp.round || EggArt.ROUND % stamp.rows[0].length() == 0, stamp.name());
		}
	}

	@Test
	void undoes() {
		assertFalse(egg.undo());
		egg.mark();
		egg.paint(1, 1, Tool.FILL, Stamp.HEART, 1, 'e');
		assertTrue(egg.undo());
		assertEquals(EggArt.BLANK.cells(), egg.cells());
	}
}
