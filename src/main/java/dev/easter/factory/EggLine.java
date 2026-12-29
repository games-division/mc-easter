// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

/**
 * Where the eggs on the belts are. They aren't real: every game works them out from the time and draws them, so a busy
 * factory costs the server nothing. A belt knows only how far along the line it is.
 */
public final class EggLine {
	private EggLine() {}

	/** How long an egg takes over a block. The belt's texture moves at the same speed (a pixel a tick). */
	public static final int TICKS_PER_BLOCK = 16;

	/** What's on the belt, in the order it's made. */
	public static final int NOTHING = 0, TRAY = 1, MILK = 2, DARK = 3, WHITE = 4, EGG = 5, BANDS = 6, PAINTED = 7, FOIL = 8, BASKET = 9;

	/** The three chocolates: which vat fills the tray. */
	public static final int CHOCOLATES = 3, FOILS = 6;

	/** How far into this block an egg is, 0 to 1, or -1 if there's none on it. {@code gap}: blocks from one egg to the next (0: resting). */
	public static double on(double time, int along, int gap) {
		if (gap <= 0) {
			return -1;
		}
		double far = floorMod(time / TICKS_PER_BLOCK - along, gap);
		return far < 1 ? far : -1;
	}

	/** Which egg that is: it keeps the number all the way along. */
	public static long number(double time, int along, int gap) {
		return (long) Math.floor((time / TICKS_PER_BLOCK - along) / gap);
	}

	/** Which chocolate it's made of (0 milk, 1 dark, 2 white). */
	public static int chocolate(long number) {
		return (int) Math.floorMod(number, (long) CHOCOLATES);
	}

	public static int foil(long number) {
		return (int) Math.floorMod(number * 5 + Math.floorDiv(number, 7), (long) FOILS);
	}

	/** Whether the tray has been filled yet, once past the vats up to {@code load}. */
	public static boolean filled(int load, int chocolate) {
		return load >= MILK + chocolate;
	}

	/** The mould is under the spout for this much of its way over the block: the chocolate lands in it from the first to the second. */
	private static final double LANDS = 0.25, STOPS = 0.75, FALLS = 0.06;

	/**
	 * The chocolate in the air as the mould it's meant for goes by, {@code on} the way over the block under the spout: how
	 * far up its lower and upper ends are, 0 at the mould and 1 at the spout. The same if there's none.
	 */
	public static double[] pour(double on) {
		return new double[] {1 - clamp((on - LANDS + FALLS) / FALLS), 1 - clamp((on - STOPS) / FALLS)};
	}

	/** How full that mould is by then, 0 to 1. */
	public static double fill(double on) {
		return clamp((on - LANDS) / (STOPS - LANDS));
	}

	/**
	 * What the press is doing: where its head is, in blocks along the belt from the middle of this one, and how far down
	 * it is, 0 to 1. It goes along with each mould, right down over it as the egg's made, then goes back for the next.
	 */
	public static double[] press(double time, int along, int gap) {
		if (gap <= 0) {
			return new double[] {0, 0};
		}
		double far = floorMod(time / TICKS_PER_BLOCK - along, gap);
		if (far >= 1) {
			return new double[] {0.5 - ease((far - 1) / (gap - 1)), 0};
		}
		return new double[] {far - 0.5, ease(clamp(Math.min(far, 1 - far) / 0.35))};
	}

	private static double ease(double t) {
		return t * t * (3 - 2 * t);
	}

	private static double clamp(double v) {
		return Math.min(1, Math.max(0, v));
	}

	private static double floorMod(double a, double b) {
		return a - Math.floor(a / b) * b;
	}
}
