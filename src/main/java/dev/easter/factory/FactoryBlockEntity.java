// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A belt, or a machine's moving part: where on the line it is, and what the eggs on it look like (see {@link EggLine}). */
public class FactoryBlockEntity extends BlockEntity {
	private int along, load, after;

	public FactoryBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FACTORY, pos, state);
	}

	public void set(int along, int load, int after) {
		this.along = along;
		this.load = load;
		this.after = after;
		setChanged();
	}

	public int along() {
		return along;
	}

	/** What's on the belt as it comes in, and as it leaves. A belt someone has laid has nothing. */
	public int load() {
		return load;
	}

	public int after() {
		return after;
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.putInt("along", along);
		out.putInt("load", load);
		out.putInt("after", after);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		along = in.getIntOr("along", 0);
		load = in.getIntOr("load", 0);
		after = in.getIntOr("after", 0);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}
}
