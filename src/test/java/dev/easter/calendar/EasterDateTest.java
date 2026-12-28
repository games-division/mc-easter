// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EasterDateTest {
	@Test
	void knownYears() {
		String[] known = {"2000-04-23", "2008-03-23", "2011-04-24", "2024-03-31", "2025-04-20", "2026-04-05", "2027-03-28", "2028-04-16", "2029-04-01", "2030-04-21", "2038-04-25"};
		for (String day : known) {
			LocalDate sunday = LocalDate.parse(day);
			assertEquals(sunday, EasterDate.sunday(sunday.getYear()));
		}
	}

	@Test
	void alwaysASundayInRange() {
		for (int year = 1900; year < 2300; year++) {
			LocalDate day = EasterDate.sunday(year);
			assertEquals(DayOfWeek.SUNDAY, day.getDayOfWeek());
			assertFalse(day.isBefore(LocalDate.of(year, 3, 22)) || day.isAfter(LocalDate.of(year, 4, 25)));
		}
	}

	@Test
	void nextRollsOver() {
		assertEquals(LocalDate.of(2027, 3, 28), EasterDate.next(LocalDate.of(2026, 12, 28)));
		assertEquals(LocalDate.of(2027, 3, 28), EasterDate.next(LocalDate.of(2027, 3, 28)));
		assertEquals(LocalDate.of(2028, 4, 16), EasterDate.next(LocalDate.of(2027, 3, 29)));
	}

	@Test
	void factoryMoods() {
		assertEquals(EasterDate.Mood.STEADY, EasterDate.mood(LocalDate.of(2027, 2, 28)));
		assertEquals(EasterDate.Mood.BUSY, EasterDate.mood(LocalDate.of(2027, 3, 1)));
		assertEquals(EasterDate.Mood.BUSY, EasterDate.mood(LocalDate.of(2027, 3, 28)));
		assertEquals(EasterDate.Mood.RESTING, EasterDate.mood(LocalDate.of(2027, 3, 29)));
		assertEquals(EasterDate.Mood.STEADY, EasterDate.mood(LocalDate.of(2027, 3, 30)));
		assertTrue(EasterDate.Mood.RESTING.gap == 0);
	}
}
