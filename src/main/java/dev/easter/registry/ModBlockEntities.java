// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.registry;

import dev.easter.Easter;
import dev.easter.bunny.EasterBasketBlockEntity;
import dev.easter.bunny.HiddenEggBlockEntity;
import dev.easter.factory.EggChuteBlockEntity;
import dev.easter.factory.FactoryBlockEntity;
import dev.easter.factory.IngredientHopperBlockEntity;
import dev.easter.gift.HollowEggBlockEntity;
import dev.easter.hunt.HuntSignBlockEntity;
import dev.easter.paint.HandPaintedEggBlockEntity;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	private ModBlockEntities() {}

	/** Belts, and the machines' moving parts. */
	public static final BlockEntityType<FactoryBlockEntity> FACTORY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Easter.id("factory"),
			new BlockEntityType<>(FactoryBlockEntity::new, Set.of(ModBlocks.CONVEYOR, ModBlocks.EGG_PRESS, ModBlocks.FOIL_WRAPPER, ModBlocks.PADDLE)));
	public static final BlockEntityType<IngredientHopperBlockEntity> INGREDIENT_HOPPER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("ingredient_hopper"), new BlockEntityType<>(IngredientHopperBlockEntity::new, Set.of(ModBlocks.INGREDIENT_HOPPER)));
	public static final BlockEntityType<EggChuteBlockEntity> EGG_CHUTE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("egg_chute"), new BlockEntityType<>(EggChuteBlockEntity::new, Set.of(ModBlocks.EGG_CHUTE)));

	public static final BlockEntityType<HiddenEggBlockEntity> HIDDEN_EGG = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("hidden_egg"), new BlockEntityType<>(HiddenEggBlockEntity::new, Set.of(ModBlocks.HIDDEN_EGG)));

	public static final BlockEntityType<EasterBasketBlockEntity> EASTER_BASKET = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("easter_basket"), new BlockEntityType<>(EasterBasketBlockEntity::new, Set.of(ModBlocks.EASTER_BASKET)));

	public static final BlockEntityType<HuntSignBlockEntity> HUNT_SIGN = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("hunt_sign"), new BlockEntityType<>(HuntSignBlockEntity::new, Set.of(ModBlocks.HUNT_SIGN)));

	public static final BlockEntityType<HandPaintedEggBlockEntity> HAND_PAINTED_EGG = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("hand_painted_egg"), new BlockEntityType<>(HandPaintedEggBlockEntity::new, Set.of(ModBlocks.HAND_PAINTED_EGG)));

	public static final BlockEntityType<HollowEggBlockEntity> HOLLOW_EGG = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Easter.id("hollow_egg"), new BlockEntityType<>(HollowEggBlockEntity::new, Set.of(ModBlocks.HOLLOW_EGG)));

	public static void init() {}
}
