// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.calendar.EasterDate;
import dev.easter.hunt.HuntSignBlockEntity;
import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A hidden egg: one of the Easter Bunny's, for someone in particular, or one hidden for a hunt (see dev.easter.hunt). */
public class HiddenEggBlockEntity extends BlockEntity {
	private int foil, chocolate;
	private @Nullable UUID owner;
	private String name = "";
	/** The last day it's kept for them. */
	private long keptUntil;

	/** For a hunt: the egg itself, the plant it's in, the hunt's sign, and who hid it. */
	private ItemStack egg = ItemStack.EMPTY;
	private @Nullable BlockState plant;
	private @Nullable BlockPos sign;
	private @Nullable UUID hider;

	public HiddenEggBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HIDDEN_EGG, pos, state);
	}

	void hide(int foil, int chocolate, UUID owner, String name, long keptUntil) {
		this.foil = foil;
		this.chocolate = chocolate;
		this.owner = owner;
		this.name = name;
		this.keptUntil = keptUntil;
		setChanged();
	}

	/** Hides it for a hunt. */
	public void hide(ItemStack egg, @Nullable BlockState plant, BlockPos sign, UUID hider, String name) {
		this.egg = egg;
		this.plant = plant;
		this.sign = sign;
		this.hider = hider;
		this.name = name;
		setChanged();
	}

	/** The egg, as it'll be when it's found. */
	public ItemStack egg() {
		return egg.isEmpty() ? ModItems.wrapped(ModItems.CHOCOLATE_EGGS.get(Math.floorMod(chocolate, ModItems.CHOCOLATE_EGGS.size())), foil, 1) : egg.copy();
	}

	public @Nullable BlockState plant() {
		return plant;
	}

	public @Nullable BlockPos sign() {
		return sign;
	}

	/** Its hunt, if it's for one that's still there. */
	@Nullable HuntSignBlockEntity hunt() {
		return sign != null && level != null && level.isLoaded(sign) && level.getBlockEntity(sign) instanceof HuntSignBlockEntity hunt ? hunt : null;
	}

	/** Why this player can't have it, or null if they can. */
	@Nullable Component refuses(Player player) {
		if (sign != null) {
			HuntSignBlockEntity hunt = hunt();
			String why = hunt == null ? null : hunt.refuses(player, hider);
			return why == null ? null : Component.translatable("message.easter.hunt." + why);
		}
		return isFor(player.getUUID(), EasterDate.today().toEpochDay()) ? null : Component.translatable("message.easter.egg.kept", name);
	}

	public int foil() {
		return foil;
	}

	public @Nullable UUID owner() {
		return owner;
	}

	/** Whether this player may have it on this day: for the first day it's only for whoever it was hidden for. */
	private boolean isFor(UUID player, long today) {
		return owner == null || owner.equals(player) || today > keptUntil;
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.putInt("foil", foil);
		out.putInt("chocolate", chocolate);
		out.storeNullable("owner", UUIDUtil.CODEC, owner);
		out.putString("name", name);
		out.putLong("kept_until", keptUntil);
		if (!egg.isEmpty()) {
			out.store("egg", ItemStack.CODEC, egg);
		}
		out.storeNullable("plant", BlockState.CODEC, plant);
		out.storeNullable("sign", BlockPos.CODEC, sign);
		out.storeNullable("hider", UUIDUtil.CODEC, hider);
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		foil = in.getIntOr("foil", 0);
		chocolate = in.getIntOr("chocolate", 0);
		owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
		name = in.getStringOr("name", "");
		keptUntil = in.getLongOr("kept_until", 0);
		egg = in.read("egg", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		plant = in.read("plant", BlockState.CODEC).orElse(null);
		sign = in.read("sign", BlockPos.CODEC).orElse(null);
		hider = in.read("hider", UUIDUtil.CODEC).orElse(null);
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
