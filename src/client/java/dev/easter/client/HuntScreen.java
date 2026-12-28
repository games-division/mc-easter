// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import dev.easter.hunt.HuntPayload;
import dev.easter.hunt.HuntScores;
import dev.easter.hunt.HuntSignBlockEntity;
import dev.easter.hunt.HuntSignBlockEntity.Phase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The hunt sign's screen: how the hunt's going and, for whoever runs it, its settings and the bell. */
final class HuntScreen extends Screen {
	private static final int W = 220, LISTED = 5;
	private final BlockPos pos;
	private String shown = "";

	private HuntScreen(BlockPos pos) {
		super(Component.translatable("block.easter.hunt_sign"));
		this.pos = pos;
	}

	static void open(BlockPos pos) {
		Minecraft.getInstance().gui.setScreen(new HuntScreen(pos));
	}

	private @Nullable HuntSignBlockEntity sign() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level != null && mc.level.getBlockEntity(pos) instanceof HuntSignBlockEntity sign ? sign : null;
	}

	/** Everything the screen shows, to see when it's changed. */
	private static String look(HuntSignBlockEntity s) {
		return s.phase() + " " + s.left() + " " + s.minutes() + " " + s.radius() + " " + s.scores().list() + (s.phase() == Phase.ON ? " " + s.secondsLeft() : "");
	}

	private void text(int y, Component line) {
		addRenderableWidget(new StringWidget((width - W) / 2, y, W, 12, line, font));
	}

	private void send(int action, int minutes, int radius) {
		ClientPlayNetworking.send(new HuntPayload(pos, action, minutes, radius));
	}

	@Override
	protected void init() {
		HuntSignBlockEntity s = sign();
		if (s == null || minecraft.player == null) {
			return;
		}
		shown = look(s);
		HuntScores scores = s.scores();
		boolean runs = s.runBy(minecraft.player);
		int x = (width - W) / 2, places = s.phase() == Phase.HIDING ? 0 : Math.min(LISTED, scores.list().size());
		int y = Math.max(8, height / 2 - 70 - places * 6);
		text(y, title);
		y += 16;
		if (s.phase() == Phase.HIDING) {
			text(y, Component.translatable("screen.easter.hunt.hidden", s.left()));
			y += 12;
			text(y, Component.translatable("screen.easter.hunt.how"));
		} else {
			text(y, s.phase() == Phase.ON ? Component.translatable("message.easter.hunt.bar", scores.total(), scores.total() + s.left(), HuntSignBlockEntity.clock(s.secondsLeft()))
					: Component.translatable(s.left() == 0 ? "message.easter.hunt.over.all" : "message.easter.hunt.over", s.left()));
			for (int i = 0; i < places; i++) {
				y += 12;
				text(y, Component.translatable("message.easter.hunt.place", scores.place(i), scores.list().get(i).name(), scores.list().get(i).eggs()));
			}
		}
		y += 20;
		if (runs && s.phase() != Phase.ON) {
			addRenderableWidget(CycleButton.<Integer>builder(n -> Component.translatable("screen.easter.hunt.minutes", n), s::minutes).withValues(HuntSignBlockEntity.MINUTES)
					.create(x, y, W, 20, Component.translatable("screen.easter.hunt.time"), (b, n) -> send(HuntPayload.SET, n, s.radius())));
			y += 24;
			addRenderableWidget(CycleButton.<Integer>builder(n -> Component.translatable("screen.easter.hunt.blocks", n), s::radius).withValues(HuntSignBlockEntity.RADII)
					.create(x, y, W, 20, Component.translatable("screen.easter.hunt.size"), (b, n) -> send(HuntPayload.SET, s.minutes(), n)));
			y += 24;
		}
		int half = W / 2 - 2;
		addRenderableWidget(Button.builder(Component.translatable("screen.easter.hunt.edge"), b -> {
			send(HuntPayload.EDGE, 0, 0);
			onClose();
		}).bounds(x, y, runs ? half : W, 20).build());
		if (runs) {
			Button bell = addRenderableWidget(Button.builder(Component.translatable(s.phase() == Phase.ON ? "screen.easter.hunt.stop" : "screen.easter.hunt.start"), b -> {
				send(HuntPayload.BELL, 0, 0);
				onClose();
			}).bounds(x + W / 2 + 2, y, half, 20).build());
			bell.active = s.phase() == Phase.ON || s.left() > 0;
		}
	}

	@Override
	public void tick() {
		super.tick();
		HuntSignBlockEntity s = sign();
		if (s == null || minecraft.player == null || minecraft.player.distanceToSqr(Vec3.atCenterOf(pos)) > 64) {
			onClose();
		} else if (!shown.equals(look(s))) {
			rebuildWidgets();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
