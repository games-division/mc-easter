// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The recipe book shows only recipes a player has unlocked, so each recipe needs an advancement that unlocks it. */
class RecipeBookTest {
	private static final Path DATA = folder();

	private static Path folder() {
		try {
			return Path.of(RecipeBookTest.class.getResource("/data/easter/recipe").toURI()).getParent();
		} catch (URISyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	private static List<String> names(String folder) throws Exception {
		try (var files = Files.list(DATA.resolve(folder))) {
			return files.map(f -> f.getFileName().toString().replace(".json", "")).sorted().toList();
		}
	}

	private static JsonObject read(String folder, String name) throws Exception {
		return JsonParser.parseString(Files.readString(DATA.resolve(folder).resolve(name + ".json"))).getAsJsonObject();
	}

	/** Every item or tag that a recipe's made from; for dyeing, only the item to dye. */
	private static Set<String> ingredients(JsonObject recipe) {
		Set<String> out = new HashSet<>();
		if (recipe.has("target")) {
			add(recipe.get("target"), out);
		} else if (recipe.has("ingredients")) {
			add(recipe.get("ingredients"), out);
		} else {
			recipe.getAsJsonObject("key").asMap().values().forEach(e -> add(e, out));
		}
		return out;
	}

	private static void add(JsonElement e, Set<String> out) {
		if (e.isJsonArray()) {
			e.getAsJsonArray().forEach(i -> add(i, out));
		} else if (e.isJsonObject()) {
			out.add(e.getAsJsonObject().get("base").getAsString()); // an item with certain components, such as a water bottle
		} else {
			out.add(e.getAsString());
		}
	}

	@Test
	void everyRecipeIsUnlockedByAnyOfItsIngredients() throws Exception {
		List<String> recipes = names("recipe");
		assertTrue(recipes.size() >= 11);
		assertEquals(recipes, names("advancement/recipes"));
		for (String name : recipes) {
			JsonObject a = read("advancement/recipes", name);
			assertEquals("minecraft:recipes/root", a.get("parent").getAsString(), name);
			assertEquals("[\"easter:" + name + "\"]", a.getAsJsonObject("rewards").get("recipes").toString());
			JsonObject criteria = a.getAsJsonObject("criteria");
			Set<String> unlockedBy = new HashSet<>();
			for (JsonElement e : criteria.asMap().values()) {
				JsonObject conditions = e.getAsJsonObject().getAsJsonObject("conditions");
				if (e.getAsJsonObject().get("trigger").getAsString().equals("minecraft:recipe_unlocked")) {
					assertEquals("easter:" + name, conditions.get("recipes").getAsString());
				} else {
					unlockedBy.add(conditions.getAsJsonArray("items").get(0).getAsJsonObject().get("items").getAsString());
				}
			}
			assertEquals(ingredients(read("recipe", name)), unlockedBy, name);
			JsonArray requirements = a.getAsJsonArray("requirements");
			assertEquals(1, requirements.size(), name + ": any one of them is enough");
			Set<String> any = new HashSet<>();
			requirements.get(0).getAsJsonArray().forEach(e -> any.add(e.getAsString()));
			assertEquals(criteria.keySet(), any, name);
		}
	}
}
