// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.factory.EggLine;
import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** What's in an Easter basket, whose it is, and since when it's been out. */
public class EasterBasketBlockEntity extends BlockEntity {
	static final int ROOM = 9;

	private final List<ItemStack> things = new ArrayList<>();
	private boolean carrot;
	private @Nullable UUID owner;
	private long since;

	public EasterBasketBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.EASTER_BASKET, pos, state);
	}

	void placedBy(UUID owner, long now) {
		this.owner = owner;
		since = now;
		setChanged();
	}

	public List<ItemStack> things() {
		return things;
	}

	public boolean carrot() {
		return carrot;
	}

	/** Whether it's this player's, empty (but for a carrot), and has been since before then. */
	boolean waiting(UUID player, long then) {
		return player.equals(owner) && things.isEmpty() && since <= then;
	}

	/** Puts a carrot in, or an egg. False if there's no room. */
	boolean put(ItemStack one) {
		if (one.is(Items.CARROT)) {
			if (carrot) {
				return false;
			}
			carrot = true;
		} else if (things.size() < ROOM) {
			things.add(one);
		} else {
			return false;
		}
		changed();
		return true;
	}

	/** Everything in it, which leaves it empty. */
	List<ItemStack> empty(long now) {
		List<ItemStack> all = new ArrayList<>(things);
		if (carrot) {
			all.add(new ItemStack(Items.CARROT));
		}
		things.clear();
		carrot = false;
		since = now;
		changed();
		return all;
	}

	/** The Easter Bunny fills it. Returns whether there was a carrot for him: he leaves a golden egg for that. */
	boolean fill(RandomSource random) {
		for (int i = 0; i < 6; i++) {
			things.add(ModItems.wrapped(ModItems.CHOCOLATE_EGGS.get(i % EggLine.CHOCOLATES), random.nextInt(EggLine.FOILS), 1));
		}
		Item[] treats = {Items.CHERRY_SAPLING, Items.PINK_TULIP, Items.COOKIE, Items.ALLIUM, Items.HONEY_BOTTLE};
		things.add(new ItemStack(treats[random.nextInt(treats.length)]));
		boolean had = carrot;
		if (had) {
			things.add(new ItemStack(ModItems.GOLDEN_EGG));
			carrot = false;
		}
		changed();
		return had;
	}

	private void changed() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			empty(0).forEach(stack -> Block.popResource(level, pos, stack));
		}
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.store("things", ItemStack.CODEC.listOf(), things);
		out.putBoolean("carrot", carrot);
		out.storeNullable("owner", UUIDUtil.CODEC, owner);
		out.putLong("since", since);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		things.clear();
		in.read("things", ItemStack.CODEC.listOf()).ifPresent(things::addAll);
		carrot = in.getBooleanOr("carrot", false);
		owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
		since = in.getLongOr("since", 0);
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
