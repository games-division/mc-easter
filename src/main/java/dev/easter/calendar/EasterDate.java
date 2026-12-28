// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.calendar;

import java.time.Clock;
import java.time.LocalDate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * The one place that decides what day it is, and when Easter is (DESIGN section 2). The real date is the server's, in
 * its own time zone. Ops can pretend it's another with {@code /easter date}, until the server restarts.
 */
public final class EasterDate {
	private EasterDate() {}

	/** How the factory is: an egg every other block, on every block in the run-up to Easter, or stopped on Easter Monday. */
	public enum Mood {
		STEADY(2), BUSY(1), RESTING(0);

		/** Blocks from one egg to the next (0: none). */
		public final int gap;

		Mood(int gap) {
			this.gap = gap;
		}
	}

	/** The four days of Easter, or none of them. */
	public enum Day { FRIDAY, SATURDAY, SUNDAY, MONDAY, NONE }

	public static Day day() {
		return day(today());
	}

	static Day day(LocalDate date) {
		long from = date.toEpochDay() - sunday(date.getYear()).toEpochDay() + 2;
		return from >= 0 && from < 4 ? Day.values()[(int) from] : Day.NONE;
	}

	/** The factory is busy for this many days up to Easter Sunday. */
	static final int BUSY_DAYS = 28;

	private static final Clock CLOCK = Clock.systemDefaultZone();
	private static volatile @Nullable LocalDate override;
	private static @Nullable Mood told;

	/** Easter Sunday that year, by the Gregorian reckoning (Meeus, Jones and Butcher): right for every year. */
	public static LocalDate sunday(int year) {
		int a = year % 19, b = year / 100, c = year % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
		int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7, m = (a + 11 * h + 22 * l) / 451;
		int n = h + l - 7 * m + 114;
		return LocalDate.of(year, n / 31, n % 31 + 1);
	}

	/** The next Easter Sunday from this day, or that day itself. */
	public static LocalDate next(LocalDate from) {
		LocalDate thisYear = sunday(from.getYear());
		return from.isAfter(thisYear) ? sunday(from.getYear() + 1) : thisYear;
	}

	public static LocalDate today() {
		LocalDate pretend = override;
		return pretend == null ? LocalDate.now(CLOCK) : pretend;
	}

	public static boolean pretending() {
		return override != null;
	}

	/** Pretend it's this day, or null for the real one. */
	public static void pretend(@Nullable LocalDate day) {
		override = day;
	}

	public static Mood mood() {
		return mood(today());
	}

	static Mood mood(LocalDate day) {
		LocalDate sunday = sunday(day.getYear());
		return day.equals(sunday.plusDays(1)) ? Mood.RESTING : !day.isAfter(sunday) && day.isAfter(sunday.minusDays(BUSY_DAYS)) ? Mood.BUSY : Mood.STEADY;
	}

	/** Tells every player's game if the factory's mood has changed, so that it draws the eggs to suit. */
	public static void update(MinecraftServer server) {
		Mood now = mood();
		if (now != told) {
			told = now;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tell(player);
			}
		}
	}

	private static void tell(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, MoodPayload.TYPE)) {
			ServerPlayNetworking.send(player, new MoodPayload(mood().ordinal()));
		}
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(MoodPayload.TYPE, MoodPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> tell(handler.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 0) {
				update(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			override = null;
			told = null;
		});
	}
}
