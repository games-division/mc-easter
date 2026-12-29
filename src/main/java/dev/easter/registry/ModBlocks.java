// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.registry;

import dev.easter.Easter;
import dev.easter.bunny.EasterBasketBlock;
import dev.easter.bunny.EggSketchBlock;
import dev.easter.bunny.HiddenEggBlock;
import dev.easter.bunny.StudioBlock;
import dev.easter.factory.ChocolateBlock;
import dev.easter.factory.ConveyorBlock;
import dev.easter.factory.EggChuteBlock;
import dev.easter.factory.EggHeapBlock;
import dev.easter.factory.IngredientHopperBlock;
import dev.easter.factory.MachineBlock;
import dev.easter.gift.HollowEggBlock;
import dev.easter.gift.HollowEggItem;
import dev.easter.hunt.HuntSignBlock;
import dev.easter.paint.HandPaintedEggBlock;
import dev.easter.paint.HandPaintedEggItem;
import dev.easter.paint.PaintJarsBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	private ModBlocks() {}

	/** The glowing stone of the Warren's roof (owner, 2026-12-28). */
	public static final Block SUNSTONE = block("sunstone", Block::new,
			Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8f).sound(SoundType.AMETHYST).lightLevel(state -> 15));
	public static final Item SUNSTONE_ITEM = item("sunstone", SUNSTONE);
	/**
	 * Air that gives light, as the roof is too high up for its own to reach the floor. It really is air to the game:
	 * nothing can be aimed at it, and anything can be built or grow in its place. No item.
	 */
	public static final Block DAYLIGHT = block("daylight", AirBlock::new,
			Properties.of().replaceable().noCollision().noLootTable().air().lightLevel(state -> 15));

	/** The Warren's sky: glows as sunstone does (owner, 2026-12-28). */
	public static final Block SKYSTONE = block("skystone", Block::new,
			Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.8f).sound(SoundType.AMETHYST).lightLevel(state -> 15));
	public static final Block CLOUDSTONE = block("cloudstone", Block::new,
			Properties.of().mapColor(MapColor.SNOW).strength(0.8f).sound(SoundType.AMETHYST).lightLevel(state -> 15));

	// The egg factory.
	public static final Block CONVEYOR = block("conveyor", ConveyorBlock::new,
			Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5f).sound(SoundType.COPPER).noOcclusion());
	public static final Block EGG_PRESS = machine("egg_press");
	public static final Block FOIL_WRAPPER = machine("foil_wrapper");
	public static final Block PADDLE = machine("paddle");
	public static final Block MILK_CHOCOLATE = chocolate("milk_chocolate", MapColor.COLOR_BROWN);
	public static final Block DARK_CHOCOLATE = chocolate("dark_chocolate", MapColor.TERRACOTTA_BROWN);
	public static final Block WHITE_CHOCOLATE = chocolate("white_chocolate", MapColor.SAND);
	/** Under a spout. Nothing to see or touch: the chocolate is drawn when there's a mould to fill (see EggLine). No items. */
	public static final Block MILK_CHOCOLATE_STREAM = stream("milk_chocolate_stream");
	public static final Block DARK_CHOCOLATE_STREAM = stream("dark_chocolate_stream");
	public static final Block WHITE_CHOCOLATE_STREAM = stream("white_chocolate_stream");
	/** In the order of the chocolates in EggLine. */
	public static final List<Block> STREAMS = List.of(MILK_CHOCOLATE_STREAM, DARK_CHOCOLATE_STREAM, WHITE_CHOCOLATE_STREAM);
	/** Each works only with the other, so they can't be moved. No items. */
	public static final Block INGREDIENT_HOPPER = block("ingredient_hopper", IngredientHopperBlock::new,
			Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1, 3600000).noLootTable().sound(SoundType.COPPER).noOcclusion());
	public static final Block EGG_CHUTE = block("egg_chute", EggChuteBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(-1, 3600000).noLootTable().sound(SoundType.CHERRY_WOOD).noOcclusion());

	/** One of the Easter Bunny's eggs. It can't be broken, only found. No item. */
	public static final Block HIDDEN_EGG = block("hidden_egg", HiddenEggBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(-1, 3600000).noLootTable().noOcclusion().noCollision()
					.pushReaction(PushReaction.IMMOVEABLE).sound(SoundType.WOOL));

	/** The chocolate that flows: see ModFluids. No item but its bucket. */
	public static final Block CHOCOLATE = block("chocolate", props -> new LiquidBlock(ModFluids.CHOCOLATE, props) {},
			Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_BROWN));
	/** Eggs piled up ready to go, some of them in baskets. */
	public static final Block EGG_HEAP = block("egg_heap", EggHeapBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.3f).sound(SoundType.WOOL).noOcclusion());
	/** To leave out for the Easter Bunny, or to give. */
	public static final Block EASTER_BASKET = block("easter_basket", EasterBasketBlock::new,
			Properties.of().mapColor(MapColor.WOOD).strength(0.4f).sound(SoundType.BAMBOO_WOOD).noOcclusion().pushReaction(PushReaction.POPPED));

	/** To hide something in and give to someone. */
	public static final Block HOLLOW_EGG = block("hollow_egg", HollowEggBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.3f).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.POPPED));

	/** What players run an egg hunt from. */
	public static final Block HUNT_SIGN = block("hunt_sign", HuntSignBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(1).sound(SoundType.CHERRY_WOOD).noOcclusion());

	// The Easter Bunny's studio.
	public static final Block PAINT_JARS = block("paint_jars", PaintJarsBlock::new,
			Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.3f).sound(SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));
	public static final Block PAINTED_EGG = block("painted_egg", props -> new StudioBlock(props, 9, 14),
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.3f).sound(SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));
	/** One painted by a player: see dev.easter.paint. */
	public static final Block HAND_PAINTED_EGG = block("hand_painted_egg", HandPaintedEggBlock::new,
			Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.3f).sound(SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));
	public static final Block EGG_SKETCH = block("egg_sketch", EggSketchBlock::new,
			Properties.of().mapColor(MapColor.SNOW).strength(0.1f).sound(SoundType.WOOL).noOcclusion().noCollision().pushReaction(PushReaction.POPPED));

	private static final List<Item> TAB = new ArrayList<>();
	static {
		TAB.add(item("easter_basket", EASTER_BASKET));
		TAB.add(item("hollow_egg", HOLLOW_EGG, (block, props) -> new HollowEggItem(block, props.stacksTo(16))));
		TAB.add(item("hunt_sign", HUNT_SIGN));
		TAB.add(item("egg_heap", EGG_HEAP));
		TAB.add(item("painted_egg", PAINTED_EGG));
		TAB.add(item("hand_painted_egg", HAND_PAINTED_EGG, HandPaintedEggItem::new));
		TAB.add(item("paint_jars", PAINT_JARS));
		TAB.add(item("egg_sketch", EGG_SKETCH));
		TAB.add(ModItems.CHOCOLATE_BUCKET);
		TAB.add(ModItems.GOLDEN_EGG);
		TAB.add(ModItems.HOT_CROSS_BUN);
		TAB.add(SUNSTONE_ITEM);
		TAB.add(item("skystone", SKYSTONE));
		TAB.add(item("cloudstone", CLOUDSTONE));
		TAB.add(item("conveyor", CONVEYOR));
		TAB.add(item("egg_press", EGG_PRESS));
		TAB.add(item("foil_wrapper", FOIL_WRAPPER));
		TAB.add(item("paddle", PADDLE));
		TAB.add(item("milk_chocolate", MILK_CHOCOLATE));
		TAB.add(item("dark_chocolate", DARK_CHOCOLATE));
		TAB.add(item("white_chocolate", WHITE_CHOCOLATE));
	}

	private static Block machine(String name) {
		return block(name, MachineBlock::new, Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5f).sound(SoundType.COPPER).noOcclusion());
	}

	private static Block chocolate(String name, MapColor colour) {
		return block(name, ChocolateBlock::new, Properties.of().mapColor(colour).strength(0.6f).speedFactor(0.4f).jumpFactor(0.6f)
				.sound(SoundType.HONEY_BLOCK).noOcclusion());
	}

	private static Block stream(String name) {
		return block(name, AirBlock::new, Properties.of().replaceable().noCollision().noLootTable().noOcclusion().sound(SoundType.HONEY_BLOCK));
	}

	private static Block block(String name, Function<Properties, Block> factory, Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Easter.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
	}

	private static Item item(String name, Block block) {
		return item(name, block, BlockItem::new);
	}

	private static Item item(String name, Block block, BiFunction<Block, Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Easter.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(block, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceKey.create(Registries.CREATIVE_MODE_TAB, Easter.id("easter")),
				FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.easter")).icon(() -> new ItemStack(SUNSTONE_ITEM))
						.displayItems((params, output) -> {
							TAB.forEach(output::accept);
							for (Item egg : ModItems.CHOCOLATE_EGGS) {
								for (int foil = 0; foil < ModItems.FOILS.length; foil++) {
									output.accept(ModItems.wrapped(egg, foil, 1));
								}
							}
							for (int shell = 0; shell < ModItems.FOILS.length; shell++) {
								output.accept(ModItems.wrapped(ModItems.MINI_EGG, shell, 1));
							}
						}).build());
	}
}
