// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EggHuntTest {
	private static final long LONG_AGO = LocalDate.of(2026, 12, 1).toEpochDay();

	private static boolean due(String day, long firstSeen, int last) {
		return EggHunt.due(LocalDate.parse(day), firstSeen, last);
	}

	@Test
	void onceEachEaster() {
		assertFalse(due("2027-03-27", LONG_AGO, 0));
		assertTrue(due("2027-03-28", LONG_AGO, 0));
		assertFalse(due("2027-03-28", LONG_AGO, 2027));
		assertFalse(due("2028-04-15", LONG_AGO, 2027));
		assertTrue(due("2028-04-16", LONG_AGO, 2027));
	}

	@Test
	void waitsForThoseWhoAreAwayButNotForNewcomers() {
		assertTrue(due("2027-08-01", LONG_AGO, 0));
		assertTrue(due("2027-04-05", LocalDate.of(2027, 4, 5).toEpochDay(), 0));
		assertFalse(due("2027-08-01", LocalDate.of(2027, 8, 1).toEpochDay(), 0));
	}
}
