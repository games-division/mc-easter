// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.easter.bunny.EasterBunny;
import dev.easter.bunny.EggHunt;
import dev.easter.calendar.EasterDate;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /easter date} (ops only): what day the mod thinks it is, and when Easter is. {@code /easter date friday},
 * {@code saturday}, {@code sunday}, {@code monday} or {@code YYYY-MM-DD} pretends it's that day, for the whole server,
 * until {@code /easter date real} or a restart.
 *
 * <p>{@code /easter bunny visit [players]} hides eggs for them now, whatever the date, and doesn't use up their Easter;
 * {@code /easter bunny basket [players]} fills the basket they've left out;
 * {@code /easter bunny work [players]} sends the one near them up to his desk;
 * {@code /easter bunny glimpse [players]} puts the Bunny where they might see him.
 */
public final class EasterCommand {
	private EasterCommand() {}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, selection) -> dispatcher.register(Commands.literal("easter")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("date").executes(EasterCommand::show)
						.then(Commands.argument("day", StringArgumentType.word())
								.suggests((ctx, b) -> SharedSuggestionProvider.suggest(new String[] {"friday", "saturday", "sunday", "monday", "real"}, b))
								.executes(EasterCommand::set)))
				.then(Commands.literal("bunny")
						.then(bunny("visit", player -> EggHunt.visit(player, 1) > 0))
						.then(bunny("basket", player -> EggHunt.fillBasket(player, 0)))
						.then(bunny("work", EasterCommand::work))
						.then(bunny("glimpse", EggHunt::glimpse)))));
	}

	/** Sends the Bunny near this player up to his desk. */
	private static boolean work(ServerPlayer player) {
		return player.level().getEntitiesOfClass(EasterBunny.class, player.getBoundingBox().inflate(48)).stream().anyMatch(EasterBunny::work);
	}

	/** For the players named, or whoever typed it. Fails if it didn't work for any of them. */
	private static LiteralArgumentBuilder<CommandSourceStack> bunny(String name, Predicate<ServerPlayer> act) {
		return Commands.literal(name).executes(ctx -> bunny(ctx, name, List.of(ctx.getSource().getPlayerOrException()), act))
				.then(Commands.argument("players", EntityArgument.players()).executes(ctx -> bunny(ctx, name, EntityArgument.getPlayers(ctx, "players"), act)));
	}

	private static int bunny(CommandContext<CommandSourceStack> ctx, String name, Collection<ServerPlayer> players, Predicate<ServerPlayer> act) {
		int n = (int) players.stream().filter(act).count();
		if (n == 0) {
			ctx.getSource().sendFailure(Component.translatable(name.equals("basket") ? "commands.easter.bunny.no_basket" : name.equals("work") ? "commands.easter.bunny.no_work" : "commands.easter.bunny.nowhere"));
		} else {
			ctx.getSource().sendSuccess(() -> Component.translatable("commands.easter.bunny." + name, n), true);
		}
		return n;
	}

	private static int show(CommandContext<CommandSourceStack> ctx) {
		LocalDate today = EasterDate.today();
		ctx.getSource().sendSuccess(() -> Component.translatable(EasterDate.pretending() ? "commands.easter.date.pretend" : "commands.easter.date.real",
				today.toString(), EasterDate.next(today).toString()), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> ctx) {
		String arg = StringArgumentType.getString(ctx, "day");
		LocalDate day;
		if (arg.equals("real")) {
			day = null;
		} else {
			EasterDate.pretend(null);
			LocalDate sunday = EasterDate.next(EasterDate.today());
			try {
				day = switch (arg) {
					case "friday" -> sunday.minusDays(2);
					case "saturday" -> sunday.minusDays(1);
					case "sunday" -> sunday;
					case "monday" -> sunday.plusDays(1);
					default -> LocalDate.parse(arg);
				};
			} catch (DateTimeParseException e) {
				ctx.getSource().sendFailure(Component.translatable("commands.easter.date.bad", arg));
				return 0;
			}
		}
		EasterDate.pretend(day);
		EasterDate.update(ctx.getSource().getServer());
		return show(ctx);
	}
}
