// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.calendar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import net.minecraft.world.food.FoodProperties;
import org.junit.jupiter.api.Test;

class GoodFridayTest {
	@Test
	void twiceAsFilling() {
		FoodProperties cod = new FoodProperties(5, 6, false);
		assertEquals(new FoodProperties(10, 12, false), GoodFriday.twice(cod));
	}

	@Test
	void onlyOnTheDay() {
		assertEquals(EasterDate.Day.FRIDAY, EasterDate.day(LocalDate.of(2027, 3, 26)));
		assertEquals(EasterDate.Day.NONE, EasterDate.day(LocalDate.of(2027, 3, 25)));
		assertEquals(EasterDate.Day.SATURDAY, EasterDate.day(LocalDate.of(2027, 3, 27)));
	}
}
