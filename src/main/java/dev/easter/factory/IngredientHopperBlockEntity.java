// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What's been put in towards the next batch of eggs, and which chute they come out of. */
public class IngredientHopperBlockEntity extends BlockEntity {
	/** What one batch takes. */
	public static final int COCOA = 2, SUGAR = 1, MILK = 1;

	private int cocoa, sugar, milk;
	private @Nullable BlockPos chute;
	private int ticks;

	public IngredientHopperBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.INGREDIENT_HOPPER, pos, state);
	}

	/** @param offset from here to the chute; @param ticks how long an egg takes to get there */
	public void setChute(BlockPos offset, int ticks) {
		chute = offset;
		this.ticks = ticks;
		setChanged();
	}

	public @Nullable EggChuteBlockEntity chute() {
		return chute != null && level != null && level.getBlockEntity(worldPosition.offset(chute)) instanceof EggChuteBlockEntity be ? be : null;
	}

	public int ticks() {
		return ticks;
	}

	/** How many more of it the batch being filled needs. */
	public int needs(Ingredient what) {
		return switch (what) {
			case COCOA -> COCOA - cocoa;
			case SUGAR -> SUGAR - sugar;
			case MILK -> MILK - milk;
		};
	}

	/** Puts some in. True if that was the last of a batch, which is then on its way. */
	public boolean add(Ingredient what, int count) {
		switch (what) {
			case COCOA -> cocoa += count;
			case SUGAR -> sugar += count;
			case MILK -> milk += count;
		}
		boolean full = cocoa >= COCOA && sugar >= SUGAR && milk >= MILK;
		if (full) {
			cocoa = sugar = milk = 0;
		}
		setChanged();
		return full;
	}

	public enum Ingredient { COCOA, SUGAR, MILK }

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.putInt("cocoa", cocoa);
		out.putInt("sugar", sugar);
		out.putInt("milk", milk);
		out.putInt("ticks", ticks);
		out.storeNullable("chute", BlockPos.CODEC, chute);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		cocoa = in.getIntOr("cocoa", 0);
		sugar = in.getIntOr("sugar", 0);
		milk = in.getIntOr("milk", 0);
		ticks = in.getIntOr("ticks", 0);
		chute = in.read("chute", BlockPos.CODEC).orElse(null);
	}
}
