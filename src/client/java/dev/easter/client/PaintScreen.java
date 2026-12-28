// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.easter.paint.EggArt;
import dev.easter.paint.EggCanvas;
import dev.easter.paint.EggCanvas.Stamp;
import dev.easter.paint.EggCanvas.Tool;
import dev.easter.paint.EggPainting;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Painting an egg: its shell laid out flat to paint on, and the egg itself beside it, turning to show where you are. */
final class PaintScreen extends Screen {
	private static final int ROUND = EggArt.ROUND, DOWN = EggArt.DOWN, GAP = 4, TILE = 15;
	private static final int FRAME = 0xFF6B4A35, PICKED = 0xFFFFFFFF, WORDS = 0xFFFFFFFF, QUIET = 0xFFC8C0D0;
	/** The tools as last left, for the next egg. */
	private static Tool tool = Tool.BRUSH;
	private static Stamp stamp = Stamp.HEART;
	private static int times = 1;
	private static char paint = EggArt.letter(DyeColor.PINK);
	/** A painting left unfinished, and what the egg was like before it. */
	private static @Nullable String draft, draftOf;

	private final BlockPos pos;
	private final InteractionHand hand;
	private final EggArt start;
	private final EggCanvas canvas;
	private final Set<DyeColor> dyes;
	private int cell, left, top, eggHigh, eggMiddle;
	private float turn;
	private long last;
	/** Where the brush last was, while it's down, and which button's holding it there. */
	private int brushX, brushY, down = -1;
	private boolean finished;

	private PaintScreen(BlockPos pos, InteractionHand hand, EggArt start, Set<DyeColor> dyes) {
		super(Component.translatable("screen.easter.paint"));
		this.pos = pos;
		this.hand = hand;
		this.start = start;
		this.dyes = dyes;
		canvas = new EggCanvas(start.cells());
		if (draft != null && start.cells().equals(draftOf)) {
			canvas.mark(); // so that Undo gives the clean egg
			canvas.load(draft);
		}
		if (paint != EggArt.BARE && !dyes.contains(DyeColor.byId(paint - 'a'))) {
			paint = dyes.isEmpty() ? EggArt.BARE : EggArt.letter(dyes.stream().min(java.util.Comparator.naturalOrder()).get());
		}
	}

	static void open(BlockPos pos, InteractionHand hand) {
		Minecraft mc = Minecraft.getInstance();
		EggArt start = mc.player == null ? null : EggPainting.start(mc.player.getItemInHand(hand));
		if (start != null) {
			mc.gui.setScreen(new PaintScreen(pos, hand, start, new HashSet<>(EggPainting.dyes(mc.player, start))));
		}
	}

	/** Something small to pick: a colour, or a stamp. */
	private final class Tile extends AbstractWidget {
		private final Runnable pick;
		private final BooleanSupplier picked;
		private final TileFace face;

		Tile(int x, int y, Component name, BooleanSupplier picked, TileFace face, Runnable pick) {
			super(x, y, TILE, TILE, name);
			this.pick = pick;
			this.picked = picked;
			this.face = face;
			setTooltip(Tooltip.create(name));
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean twice) {
			pick.run();
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
			int x = getX(), y = getY();
			g.fill(x, y, x + TILE, y + TILE, picked.getAsBoolean() ? PICKED : isHoveredOrFocused() && active ? 0xFFFFD36B : FRAME);
			face.draw(g, x + 1, y + 1);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}

	private interface TileFace {
		void draw(GuiGraphicsExtractor g, int x, int y);
	}

	private static Component name(String kind, Enum<?> thing) {
		return Component.translatable("screen.easter.paint." + kind + "." + thing.name().toLowerCase(Locale.ROOT));
	}

	@Override
	protected void init() {
		cell = Mth.clamp(Math.min((width - 110) / ROUND, (height - 136) / DOWN), 5, 12);
		int wide = ROUND * cell, high = DOWN * cell, eggWide = Math.round(high * 0.75F), all = eggWide + 14 + wide;
		eggHigh = high;
		eggMiddle = (width - all) / 2 + eggWide / 2;
		left = (width - all) / 2 + eggWide + 14;
		top = Math.max(20, (height - high - 116) / 2 + 20);

		int y = top + high + 16, x = (width - (DyeColor.VALUES.size() + 1) * (TILE + 1)) / 2;
		tile(x, y, Component.translatable("screen.easter.paint.bare"), EggArt.BARE, true);
		for (DyeColor dye : DyeColor.VALUES) {
			x += TILE + 1;
			boolean has = dyes.contains(dye);
			Component name = Component.translatable("item.minecraft." + dye.getName() + "_dye");
			tile(x, y, has ? name : Component.translatable("screen.easter.paint.needs", name), EggArt.letter(dye), has);
		}

		y += TILE + GAP;
		int w = Math.min(300, width - 16), each = (w - (Tool.values().length - 1) * 2) / Tool.values().length;
		x = (width - w) / 2;
		for (Tool one : Tool.values()) {
			Button b = addRenderableWidget(Button.builder(name("tool", one), button -> {
				tool = one;
				rebuildWidgets();
			}).bounds(x, y, each, 20).build());
			b.active = tool != one;
			x += each + 2;
		}

		y += 20 + GAP;
		x = (width - w) / 2;
		for (Stamp one : Stamp.values()) {
			addRenderableWidget(new Tile(x, y + 2, name("stamp", one), () -> tool == Tool.STAMP && stamp == one, (g, tx, ty) -> icon(g, one, tx, ty), () -> {
				stamp = one;
				tool = Tool.STAMP;
				rebuildWidgets();
			}));
			x += TILE + 1;
		}
		x += 2;
		addRenderableWidget(CycleButton.<Integer>builder(n -> Component.translatable("screen.easter.paint.times", n), () -> times).withValues(List.of(1, 2, 4, 8)).displayOnlyValue()
				.withTooltip(n -> Tooltip.create(Component.translatable("screen.easter.paint.times.tip")))
				.create(x, y, (width + w) / 2 - x, 20, Component.translatable("screen.easter.paint.times.name"), (b, n) -> times = n));

		y += 20 + GAP;
		each = (w - 6) / 4;
		x = (width - w) / 2;
		button(x, y, each, "undo", () -> canvas.undo(), canvas::canUndo);
		button(x + each + 2, y, each, "clear", () -> {
			canvas.mark();
			canvas.clear();
		}, () -> !canvas.cells().equals(EggArt.BLANK.cells()));
		button(x + 2 * (each + 2), y, each, "later", this::onClose, () -> true);
		button(x + 3 * (each + 2), y, each, "done", this::finish, () -> !canvas.cells().equals(start.cells()));
	}

	private void tile(int x, int y, Component name, char colour, boolean has) {
		Tile tile = addRenderableWidget(new Tile(x, y, name, () -> paint == colour, (g, tx, ty) -> {
			int side = TILE - 2, rgb = 0xFF000000 | EggArt.colour(colour, start.shell());
			g.fill(tx, ty, tx + side, ty + side, has ? rgb : 0xFF3A3340);
			if (!has) { // only a dab of it, to show what it'd be
				g.fill(tx + 4, ty + 4, tx + side - 4, ty + side - 4, rgb);
			}
		}, () -> paint = colour));
		tile.active = has;
	}

	private void button(int x, int y, int w, String key, Runnable press, BooleanSupplier when) {
		addRenderableWidget(new Button.Plain(x, y, w, 20, Component.translatable("screen.easter.paint." + key), b -> press.run(), Supplier::get) {
			@Override
			protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
				active = when.getAsBoolean();
				super.extractContents(g, mouseX, mouseY, partialTick);
			}
		});
	}

	/** A stamp's shape, in the middle of its tile. */
	private static void icon(GuiGraphicsExtractor g, Stamp one, int x, int y) {
		int side = TILE - 2;
		g.fill(x, y, x + side, y + side, 0xFFFFF8EC);
		List<Integer> cells = new EggCanvas(EggArt.BLANK.cells()).reach(ROUND / 2, DOWN / 2, Tool.STAMP, one, 1);
		for (int at : cells) {
			int cx = x + (at % ROUND - ROUND / 2) * 2 + 6, cy = y + (at / ROUND - DOWN / 2) * 2 + 6;
			if (cx >= x && cy >= y && cx < x + side && cy < y + side) {
				g.fill(cx, cy, Math.min(cx + 2, x + side), Math.min(cy + 2, y + side), 0xFFD8487E);
			}
		}
	}

	private int cellX(double x) {
		return Mth.floor((x - left) / cell);
	}

	private int cellY(double y) {
		return Mth.floor((y - top) / cell);
	}

	private boolean over(double x, double y) {
		return cellX(x) >= 0 && cellX(x) < ROUND && cellY(y) >= 0 && cellY(y) < DOWN;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		g.centeredText(font, title, width / 2, top - 14, WORDS);
		int wide = ROUND * cell, high = DOWN * cell;
		g.fill(left - 2, top - 2, left + wide + 2, top + high + 2, FRAME);
		boolean over = over(mouseX, mouseY);
		Set<Integer> next = over && down < 0 ? new HashSet<>(canvas.reach(cellX(mouseX), cellY(mouseY), tool, stamp, times)) : Set.of();
		for (int y = 0; y < DOWN; y++) {
			for (int x = 0; x < ROUND; x++) {
				int px = left + x * cell, py = top + y * cell;
				boolean here = next.contains(y * ROUND + x);
				int rgb = EggArt.colour(here ? paint : canvas.at(x, y), start.shell());
				g.fill(px, py, px + cell, py + cell, 0xFF000000 | rgb);
				if (here) { // not painted yet, only shown
					g.fill(px + 1, py + 1, px + cell - 1, py + cell - 1, 0x50FFFFFF);
				} else {
					g.fill(px + cell - 1, py, px + cell, py + cell, 0x14000000);
					g.fill(px, py + cell - 1, px + cell - 1, py + cell, 0x14000000);
				}
			}
		}
		g.centeredText(font, Component.translatable("screen.easter.paint.front"), left + wide / 2, top + high + 5, QUIET);
		Component back = Component.translatable("screen.easter.paint.back");
		g.text(font, back, left, top + high + 5, QUIET);
		g.text(font, back, left + wide - font.width(back), top + high + 5, QUIET);
		egg(g, over ? cellX(mouseX) + 0.5F : -1);
	}

	/** The egg itself. It turns slowly by itself, or to what's under the brush. */
	private void egg(GuiGraphicsExtractor g, float at) {
		long now = System.nanoTime();
		float since = last == 0 ? 0 : Math.min(0.1F, (now - last) / 1e9F);
		last = now;
		if (at < 0) {
			turn += since * 0.6F;
		} else {
			float to = (at - ROUND / 2F) / ROUND * Mth.TWO_PI, by = to - turn;
			by -= Mth.TWO_PI * Math.round(by / Mth.TWO_PI);
			turn += by * Math.min(1, since * 8);
		}
		float half = eggHigh * EggMesh.WIDE / EggMesh.HIGH;
		for (int y = 0; y < DOWN; y++) {
			int y0 = top + Math.round((1 - EggMesh.high(y)) * eggHigh), y1 = top + Math.round((1 - EggMesh.high(y + 1)) * eggHigh);
			float out = half * (EggMesh.out(y) + EggMesh.out(y + 1)) / 2;
			for (int x = 0; x < ROUND; x++) {
				float a0 = (x - ROUND / 2F) / ROUND * Mth.TWO_PI - turn, a1 = a0 + Mth.TWO_PI / ROUND, middle = Mth.cos((a0 + a1) / 2);
				if (middle < -0.1F) {
					continue;
				}
				// The edges of the last ones in sight would go round behind.
				int x0 = Math.round(out * (Mth.cos(a0) < 0 ? Math.signum(Mth.sin(a0)) : Mth.sin(a0))), x1 = Math.round(out * (Mth.cos(a1) < 0 ? Math.signum(Mth.sin(a1)) : Mth.sin(a1)));
				if (x1 > x0 && y1 > y0) {
					g.fill(eggMiddle + x0, y0, eggMiddle + x1, y1, shade(EggArt.colour(canvas.at(x, y), start.shell()), 0.62F + 0.38F * Math.max(0, middle) - 0.12F * y / DOWN));
				}
			}
		}
	}

	private static int shade(int rgb, float by) {
		return 0xFF000000 | (int) ((rgb >> 16 & 255) * by) << 16 | (int) ((rgb >> 8 & 255) * by) << 8 | (int) ((rgb & 255) * by);
	}

	/** Left paints, right scrapes back to the shell. */
	private void dab(int x, int y) {
		canvas.paint(x, y, tool, stamp, times, down == InputConstants.MOUSE_BUTTON_RIGHT ? EggArt.BARE : paint);
		brushX = x;
		brushY = y;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (down < 0 && over(event.x(), event.y()) && (event.button() == InputConstants.MOUSE_BUTTON_LEFT || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)) {
			down = event.button();
			canvas.mark();
			dab(cellX(event.x()), cellY(event.y()));
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (down < 0) {
			return super.mouseDragged(event, dx, dy);
		}
		if (tool == Tool.BRUSH || tool == Tool.BIG_BRUSH || tool == Tool.RING) {
			int x = Mth.clamp(cellX(event.x()), 0, ROUND - 1), y = Mth.clamp(cellY(event.y()), 0, DOWN - 1), fromX = brushX, fromY = brushY;
			int steps = Math.max(Math.abs(x - fromX), Math.abs(y - fromY)); // so that a quick stroke has no gaps
			for (int i = 1; i <= steps; i++) {
				dab(fromX + Math.round((x - fromX) * (float) i / steps), fromY + Math.round((y - fromY) * (float) i / steps));
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == down) {
			down = -1;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.shortcutKey() == 'z' && event.hasControlDownWithQuirk()) {
			canvas.undo();
			return true;
		}
		return super.keyPressed(event);
	}

	private void finish() {
		finished = true;
		ClientPlayNetworking.send(new EggPainting.Payload(pos, hand == InteractionHand.OFF_HAND, canvas.cells()));
		onClose();
	}

	@Override
	public void removed() {
		boolean keep = !finished && !canvas.cells().equals(start.cells());
		draft = keep ? canvas.cells() : null;
		draftOf = keep ? start.cells() : null;
		super.removed();
	}

	@Override
	public void tick() {
		super.tick();
		if (minecraft.player == null || !start.equals(EggPainting.start(minecraft.player.getItemInHand(hand))) || minecraft.player.distanceToSqr(Vec3.atCenterOf(pos)) > 64) {
			onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
