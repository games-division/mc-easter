// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.easter.registry.ModBlockEntities;
import dev.easter.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The batches players have started: whose they are, and when they come off the belt. Each player's are kept for them. */
public class EggChuteBlockEntity extends BlockEntity {
	/** Eggs from one batch: three times what the same ingredients make by hand. */
	public static final int BATCH = 12;

	record Order(UUID owner, long ready) {
		static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("owner").forGetter(Order::owner),
				Codec.LONG.fieldOf("ready").forGetter(Order::ready)).apply(i, Order::new));
	}

	private final List<Order> orders = new ArrayList<>();

	public EggChuteBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.EGG_CHUTE, pos, state);
	}

	void order(Player player, int ticks) {
		if (level != null) {
			orders.add(new Order(player.getUUID(), level.getGameTime() + ticks));
			level.scheduleTick(worldPosition, getBlockState().getBlock(), ticks);
			setChanged();
		}
	}

	/** Whose batches have just come in. */
	List<UUID> arrivals(long now) {
		return orders.stream().filter(o -> o.ready() <= now && o.ready() > now - 20).map(Order::owner).distinct().toList();
	}

	/** Ticks until this player's next batch: 0 if there's one waiting, -1 if there's none at all. */
	long waits(Player player, long now) {
		return orders.stream().filter(o -> o.owner().equals(player.getUUID())).mapToLong(o -> Math.max(0, o.ready() - now)).min().orElse(-1);
	}

	/** Gives them everything of theirs that's ready: a third of each chocolate. Returns how many eggs. */
	int collect(Player player, long now) {
		int batches = 0;
		for (Order order : List.copyOf(orders)) {
			if (order.owner().equals(player.getUUID()) && order.ready() <= now) {
				orders.remove(order);
				batches++;
				int foil = player.getRandom().nextInt(EggLine.FOILS);
				for (Item egg : ModItems.CHOCOLATE_EGGS) {
					player.getInventory().placeItemBackInInventory(ModItems.wrapped(egg, foil++, BATCH / ModItems.CHOCOLATE_EGGS.size()), Prediction.SERVER_ONLY);
				}
			}
		}
		setChanged();
		return batches * BATCH;
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.store("orders", Order.CODEC.listOf(), List.copyOf(orders));
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		orders.clear();
		in.read("orders", Order.CODEC.listOf()).ifPresent(orders::addAll);
	}
}
