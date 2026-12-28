// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.calendar;

import dev.easter.Easter;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** How busy the egg factory is today ({@link EasterDate.Mood}), for drawing the eggs. */
public record MoodPayload(int mood) implements CustomPacketPayload {
	public static final Type<MoodPayload> TYPE = new Type<>(Easter.id("mood"));
	public static final StreamCodec<ByteBuf, MoodPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, MoodPayload::mood, MoodPayload::new);

	@Override
	public Type<MoodPayload> type() {
		return TYPE;
	}
}
