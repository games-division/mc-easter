// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter;

import dev.easter.bunny.EggHunt;
import dev.easter.calendar.EasterDate;
import dev.easter.command.EasterCommand;
import dev.easter.hunt.Hunts;
import dev.easter.paint.EggPainting;
import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModEntities;
import dev.easter.registry.ModFluids;
import dev.easter.registry.ModItems;
import dev.easter.warren.Warren;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The Easter mod. Design: DESIGN.md. */
public class Easter implements ModInitializer {
	public static final String MOD_ID = "easter";
	public static final Logger LOG = LoggerFactory.getLogger("Easter");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModFluids.init();
		ModItems.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModEntities.init();
		EasterDate.init();
		EggHunt.init();
		Hunts.init();
		EggPainting.init();
		EasterCommand.init();
		Warren.init();
	}
}
