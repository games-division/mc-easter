// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What's painted on an egg on show, and which way round it is. */
public class HandPaintedEggBlockEntity extends BlockEntity {
	/** How far it turns at a time, in degrees. */
	public static final float STEP = 22.5F;
	private EggArt art = EggArt.BLANK;
	private int turn;

	public HandPaintedEggBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HAND_PAINTED_EGG, pos, state);
	}

	public EggArt art() {
		return art;
	}

	public int turn() {
		return turn;
	}

	void turnTo(int turn) {
		this.turn = Math.floorMod(turn, 16);
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter from) {
		super.applyImplicitComponents(from);
		art = from.getOrDefault(ModItems.EGG_ART, EggArt.BLANK);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder to) {
		super.collectImplicitComponents(to);
		to.set(ModItems.EGG_ART, art);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput out) {
		super.removeComponentsFromTag(out);
		out.discard("art");
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.store("art", EggArt.CODEC, art);
		out.putInt("turn", turn);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		art = in.read("art", EggArt.CODEC).orElse(EggArt.BLANK);
		turn = in.getIntOr("turn", 0);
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
