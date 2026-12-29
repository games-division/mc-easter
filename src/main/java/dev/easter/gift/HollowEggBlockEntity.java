// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.gift;

import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A hollow egg that's been put down: its foil, what's in it, and how cracked it is. */
public class HollowEggBlockEntity extends BlockEntity {
	/** Taps that crack it open. */
	public static final int TAPS = 3;
	/** A mouse button held down clicks every 4 ticks: a gap longer than this is a new click. */
	private static final int HELD = 6;

	private @Nullable EggGift gift;
	private int foil = ModItems.FOILS[0], cracks;
	/** All a player's game is told of what's inside. */
	private boolean full;
	/** When the button that filled it was last down, or -1 once it's been let go. */
	private long filling = -1;

	public HollowEggBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HOLLOW_EGG, pos, state);
	}

	public @Nullable EggGift gift() {
		return gift;
	}

	public boolean full() {
		return full;
	}

	public int foil() {
		return foil;
	}

	public int cracks() {
		return cracks;
	}

	void fill(EggGift gift, long now) {
		this.gift = gift;
		full = true;
		cracks = 0;
		filling = now;
		changed();
	}

	/** Is this still the click that filled it? Otherwise, holding the button a moment too long would crack it open again. */
	boolean stillFilling(long now) {
		boolean held = filling >= 0 && now - filling <= HELD;
		filling = held ? now : -1;
		return held;
	}

	/** One more crack: true if that opens it. */
	boolean crack() {
		cracks++;
		changed();
		return cracks >= TAPS;
	}

	private void changed() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter from) {
		super.applyImplicitComponents(from);
		gift = from.get(ModItems.EGG_GIFT);
		full = gift != null;
		DyedItemColor dye = from.get(DataComponents.DYED_COLOR);
		foil = dye == null ? ModItems.FOILS[0] : dye.rgb();
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder to) {
		super.collectImplicitComponents(to);
		to.set(DataComponents.DYED_COLOR, new DyedItemColor(foil));
		if (gift != null) {
			to.set(ModItems.EGG_GIFT, gift);
		}
	}

	@Override
	public void removeComponentsFromTag(ValueOutput out) {
		super.removeComponentsFromTag(out);
		out.discard("gift");
		out.discard("foil");
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.storeNullable("gift", EggGift.CODEC, gift);
		out.putInt("foil", foil);
		out.putInt("cracks", cracks);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		gift = in.read("gift", EggGift.CODEC).orElse(null);
		full = gift != null || in.getBooleanOr("full", false);
		foil = in.getIntOr("foil", ModItems.FOILS[0]);
		cracks = in.getIntOr("cracks", 0);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** Not what's inside: that's a surprise. */
	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("full", gift != null);
		tag.putInt("foil", foil);
		tag.putInt("cracks", cracks);
		return tag;
	}
}
