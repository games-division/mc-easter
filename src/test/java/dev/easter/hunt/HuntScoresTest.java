// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.hunt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HuntScoresTest {
	private final HuntScores scores = new HuntScores();

	private void find(String... names) {
		for (String name : names) {
			scores.add(new UUID(0, name.hashCode()), name);
		}
	}

	private List<String> names() {
		return scores.list().stream().map(HuntScores.Score::name).toList();
	}

	@Test
	void mostFirstAndWhoeverGotThereFirstOfThoseLevel() {
		find("ann", "bob", "cat", "bob", "ann");
		assertEquals(List.of("bob", "ann", "cat"), names());
		find("cat", "cat");
		assertEquals(List.of("cat", "bob", "ann"), names());
		assertEquals(7, scores.total());
	}

	@Test
	void levelScoresShareAPlace() {
		find("ann", "ann", "bob", "bob", "cat");
		assertEquals(1, scores.place(0));
		assertEquals(1, scores.place(1));
		assertEquals(3, scores.place(2));
	}
}
