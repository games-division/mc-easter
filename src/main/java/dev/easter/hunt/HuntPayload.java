// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.hunt;

import dev.easter.Easter;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** What the hunt sign's screen asks for. The minutes and radius only matter to {@link #SET}. */
public record HuntPayload(BlockPos pos, int action, int minutes, int radius) implements CustomPacketPayload {
	public static final int SET = 0, BELL = 1, EDGE = 2;
	public static final Type<HuntPayload> TYPE = new Type<>(Easter.id("hunt"));
	public static final StreamCodec<ByteBuf, HuntPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, HuntPayload::pos, ByteBufCodecs.VAR_INT, HuntPayload::action,
			ByteBufCodecs.VAR_INT, HuntPayload::minutes, ByteBufCodecs.VAR_INT, HuntPayload::radius, HuntPayload::new);
	/** Players farther off than this can't touch a sign. */
	private static final double REACH = 8;

	@Override
	public Type<HuntPayload> type() {
		return TYPE;
	}

	static void init() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TYPE, (ask, context) -> {
			var player = context.player();
			if (player.isSpectator() || player.distanceToSqr(Vec3.atCenterOf(ask.pos())) > REACH * REACH
					|| !(player.level().getBlockEntity(ask.pos()) instanceof HuntSignBlockEntity sign)) {
				return;
			}
			if (ask.action() == EDGE) {
				sign.showEdge(player);
			} else if (sign.runBy(player)) {
				if (ask.action() == SET) {
					sign.set(ask.minutes(), ask.radius());
				} else if (ask.action() == BELL) {
					sign.bell(player);
				}
			}
		});
	}
}
