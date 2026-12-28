// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.paint;

import dev.easter.Easter;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Painting an egg at the paint jars: any chicken's egg, or one that's been painted, to touch up. It takes one of each dye that's new to it. */
public final class EggPainting {
	private EggPainting() {}

	private static final double REACH = 8;

	/** A finished painting, for the egg in that hand. */
	public record Payload(BlockPos pos, boolean offhand, String cells) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Easter.id("paint_egg"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Payload::pos, ByteBufCodecs.BOOL, Payload::offhand,
				ByteBufCodecs.stringUtf8(EggArt.ROUND * EggArt.DOWN), Payload::cells, Payload::new);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (done, context) -> finish(context.player(), done));
	}

	/** The egg as it is before painting, or null if it's not one to paint. */
	public static @Nullable EggArt start(ItemStack stack) {
		if (stack.is(ModBlocks.HAND_PAINTED_EGG.asItem())) {
			return stack.getOrDefault(ModItems.EGG_ART, EggArt.BLANK);
		}
		return stack.is(ItemTags.EGGS) ? new EggArt(stack.is(Items.BROWN_EGG) ? 1 : stack.is(Items.BLUE_EGG) ? 2 : 0, EggArt.BLANK.cells(), "") : null;
	}

	private static @Nullable ItemStack dye(Player player, DyeColor dye) {
		for (ItemStack stack : player.getInventory()) {
			if (stack.get(DataComponents.DYE) == dye) {
				return stack;
			}
		}
		return null;
	}

	/** The dyes this player has to paint with, besides what's on the egg already. */
	public static Set<DyeColor> dyes(Player player, EggArt start) {
		Set<DyeColor> dyes = new HashSet<>(EggArt.dyes(start.cells()));
		for (DyeColor dye : DyeColor.VALUES) {
			if (player.hasInfiniteMaterials() || dye(player, dye) != null) {
				dyes.add(dye);
			}
		}
		return dyes;
	}

	private static void finish(ServerPlayer player, Payload done) {
		ItemStack egg = player.getItemInHand(done.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		EggArt start = start(egg);
		if (start == null || !EggArt.valid(done.cells()) || done.cells().equals(start.cells()) || player.isSpectator()
				|| player.distanceToSqr(Vec3.atCenterOf(done.pos())) > REACH * REACH || !player.level().getBlockState(done.pos()).is(ModBlocks.PAINT_JARS)) {
			return;
		}
		Set<DyeColor> needs = EggArt.dyes(done.cells());
		if (!dyes(player, start).containsAll(needs)) {
			player.sendOverlayMessage(Component.translatable("message.easter.paint.dyes"));
			return;
		}
		needs.removeAll(EggArt.dyes(start.cells()));
		if (!player.hasInfiniteMaterials()) {
			needs.forEach(dye -> dye(player, dye).shrink(1));
		}
		ItemStack painted = new ItemStack(ModBlocks.HAND_PAINTED_EGG);
		painted.set(ModItems.EGG_ART, new EggArt(start.shell(), done.cells(), player.getGameProfile().name()));
		painted.copyFrom(DataComponents.CUSTOM_NAME, egg);
		egg.consume(1, player);
		player.getInventory().placeItemBackInInventory(painted, Prediction.SERVER_ONLY);
		player.level().playSound(null, player.blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1.1F);
	}
}
