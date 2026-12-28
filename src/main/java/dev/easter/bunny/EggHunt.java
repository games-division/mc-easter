// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.Claims;
import dev.easter.calendar.EasterDate;
import dev.easter.factory.EggLine;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModEntities;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * The Easter Bunny's rounds (DESIGN section 3). From Easter Sunday, everyone gets eggs hidden outdoors near their bed,
 * or near where they are if that's far away: once a year, whenever they're next here. On the day itself he may be seen.
 *
 * <p>While an op is pretending it's another day, who's had eggs is only remembered until the pretending stops, so
 * nobody loses their real Easter to a test.
 */
public final class EggHunt {
	private EggHunt() {}

	public static final int EGGS = 10;
	/** With fewer good places than this he tries again later, somewhere better. */
	private static final int ENOUGH = 5;
	/** Ground with a gap this close beneath it is probably somebody's roof. */
	private static final int ROOM = 6;
	private static final int NEAREST = 4, FARTHEST = 24, UP_AND_DOWN = 10, APART = 3;
	/** Refused somewhere, he keeps this far off: each refusal is a message to the player. */
	private static final int CLAIM = 10;
	/** How far off he sees a basket, and how long it has to have been out: he doesn't come while you watch. */
	private static final int BASKET_RANGE = 32, LEFT_OUT = 30 * 20;
	/** Eggs go round your bed if you're this near it. */
	private static final int NEAR_HOME = 64;
	/** Away from home, he waits this long in case you're on the way there. */
	private static final int PATIENCE = 3 * 60 * 20;
	private static final int CHECK = 100;
	/** On average, how often somebody catches sight of him on Easter Sunday. */
	private static final int GLIMPSE = 8 * 60 * 20;

	private static final Map<UUID, Integer> joined = new HashMap<>();
	private static final Set<UUID> pretendVisits = new HashSet<>(), pretendBaskets = new HashSet<>();
	private static @Nullable LocalDate pretended;

	public static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			UUID id = handler.getPlayer().getUUID();
			joined.put(id, server.getTickCount());
			if (!EasterDate.pretending()) {
				BunnyData.get(server).firstSeen(id, EasterDate.today().toEpochDay());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> joined.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			joined.clear();
			pretendVisits.clear();
			pretendBaskets.clear();
			pretended = null;
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK == 0) {
				rounds(server);
			}
		});
	}

	private static void rounds(MinecraftServer server) {
		LocalDate today = EasterDate.today();
		boolean pretending = EasterDate.pretending();
		if (!pretending || !today.equals(pretended)) {
			pretendVisits.clear();
			pretendBaskets.clear();
			pretended = pretending ? today : null;
		}
		BunnyData data = BunnyData.get(server);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			UUID id = player.getUUID();
			int last = pretending ? (pretendVisits.contains(id) ? today.getYear() : 0) : data.visited(id);
			long known = pretending ? 0 : data.firstSeen(id, today.toEpochDay());
			boolean due = due(today, known, last);
			if (due || EasterDate.day() == EasterDate.Day.SUNDAY) { // whether or not there's room to hide eggs, or he's already been
				basket(player, data, today, pretending);
			}
			if (!due) {
				continue;
			}
			int here = server.getTickCount() - joined.getOrDefault(id, server.getTickCount());
			BlockPos home = home(player);
			if (home == null && here < PATIENCE && !pretending) {
				continue;
			}
			if (visit(player, home, ENOUGH) > 0) {
				if (pretending) {
					pretendVisits.add(id);
				} else {
					data.visit(id, today.getYear());
				}
			}
		}
		if (EasterDate.day() == EasterDate.Day.SUNDAY) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.getRandom().nextInt(GLIMPSE / CHECK) == 0) {
					glimpse(player);
				}
			}
		}
	}

	/** Fills someone's basket, if he hasn't this year. */
	private static void basket(ServerPlayer player, BunnyData data, LocalDate today, boolean pretending) {
		UUID id = player.getUUID();
		if (pretending ? !pretendBaskets.contains(id) : data.basket(id) < today.getYear()) {
			if (fillBasket(player, LEFT_OUT)) {
				if (pretending) {
					pretendBaskets.add(id);
				} else {
					data.fillBasket(id, today.getYear());
				}
			}
		}
	}

	/** Fills the nearest empty basket this player has left out by their bed or, failing that, near them. It must have been there this long. */
	public static boolean fillBasket(ServerPlayer player, int ticks) {
		BlockPos home = home(player);
		EasterBasketBlockEntity best = home == null ? null : waiting(player, home, ticks);
		if (best == null) {
			best = waiting(player, player.blockPosition(), ticks);
		}
		if (best == null) {
			return false;
		}
		boolean carrot = best.fill(player.getRandom());
		player.sendSystemMessage(Component.translatable(carrot ? "message.easter.basket.carrot" : "message.easter.basket.filled").withStyle(ChatFormatting.LIGHT_PURPLE));
		return true;
	}

	private static @Nullable EasterBasketBlockEntity waiting(ServerPlayer player, BlockPos middle, int ticks) {
		ServerLevel level = player.level();
		EasterBasketBlockEntity best = null;
		for (int x = (middle.getX() - BASKET_RANGE) >> 4; x <= (middle.getX() + BASKET_RANGE) >> 4; x++) {
			for (int z = (middle.getZ() - BASKET_RANGE) >> 4; z <= (middle.getZ() + BASKET_RANGE) >> 4; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be instanceof EasterBasketBlockEntity basket && basket.waiting(player.getUUID(), level.getGameTime() - ticks)
							&& be.getBlockPos().distSqr(middle) <= BASKET_RANGE * BASKET_RANGE
							&& (best == null || be.getBlockPos().distSqr(middle) < best.getBlockPos().distSqr(middle))) {
						best = basket;
					}
				}
			}
		}
		return best;
	}

	/**
	 * Whether someone should have eggs today: from Easter Sunday, if they haven't had this year's. After a fortnight
	 * it's only for those he knew before then, so nobody new gets Easter eggs in August.
	 */
	static boolean due(LocalDate today, long firstSeen, int lastVisited) {
		LocalDate sunday = EasterDate.sunday(today.getYear());
		return !today.isBefore(sunday) && lastVisited < today.getYear() && (!today.isAfter(sunday.plusDays(14)) || firstSeen <= sunday.toEpochDay());
	}

	/** Their bed, if they're near it. */
	private static @Nullable BlockPos home(ServerPlayer player) {
		ServerPlayer.RespawnConfig bed = player.getRespawnConfig();
		if (bed == null || !bed.respawnData().dimension().equals(player.level().dimension())) {
			return null;
		}
		BlockPos pos = bed.respawnData().pos();
		return pos.distSqr(player.blockPosition()) <= NEAR_HOME * NEAR_HOME ? pos : null;
	}

	/** Hides eggs for a player round their bed or, failing that, round them. Returns how many: none if there aren't {@code enough} places. */
	public static int visit(ServerPlayer player, int enough) {
		return visit(player, home(player), enough);
	}

	private static int visit(ServerPlayer player, @Nullable BlockPos home, int enough) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || player.isSpectator()) {
			return 0;
		}
		List<BlockPos> places = places(level, player, home == null ? player.blockPosition() : home);
		if (places.size() < enough) {
			return 0;
		}
		RandomSource random = level.getRandom();
		long until = EasterDate.today().toEpochDay();
		for (BlockPos pos : places) {
			level.setBlockAndUpdate(pos, ModBlocks.HIDDEN_EGG.defaultBlockState());
			if (level.getBlockEntity(pos) instanceof HiddenEggBlockEntity egg) {
				egg.hide(random.nextInt(EggLine.FOILS), random.nextInt(EggLine.CHOCOLATES), player.getUUID(), player.getGameProfile().name(), until);
				level.sendBlockUpdated(pos, egg.getBlockState(), egg.getBlockState(), 2);
			}
		}
		BunnyData.get(level.getServer()).start(player.getUUID(), places.size());
		player.sendSystemMessage(Component.translatable(home == null ? "message.easter.bunny.here" : "message.easter.bunny.home", places.size()).withStyle(ChatFormatting.LIGHT_PURPLE));
		level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 1.2F);
		return places.size();
	}

	/** Places outdoors for eggs, tucked in beside something where there's a choice. Only ever in empty air, on firm ground, where the player may build. */
	private static List<BlockPos> places(ServerLevel level, ServerPlayer player, BlockPos middle) {
		RandomSource random = level.getRandom();
		List<BlockPos> chosen = new ArrayList<>(), refused = new ArrayList<>();
		for (int go = 0; go < EGGS * 6 && chosen.size() < EGGS; go++) {
			BlockPos best = null;
			int bestCover = -1;
			for (int k = 0; k < 5; k++) {
				double turn = random.nextDouble() * Math.PI * 2, far = NEAREST + random.nextDouble() * (FARTHEST - NEAREST);
				BlockPos pos = outdoors(level, middle.getX() + (int) (Math.cos(turn) * far), middle.getZ() + (int) (Math.sin(turn) * far));
				if (pos == null || Math.abs(pos.getY() - middle.getY()) > UP_AND_DOWN || chosen.stream().anyMatch(p -> p.distSqr(pos) < APART * APART)
						|| refused.stream().anyMatch(p -> p.distSqr(pos) < CLAIM * CLAIM)) {
					continue;
				}
				int cover = cover(level, pos);
				if (cover > bestCover) {
					bestCover = cover;
					best = pos;
				}
			}
			if (best != null) {
				(Claims.mayBuild(player, level, best) ? chosen : refused).add(best);
			}
		}
		return chosen;
	}

	/** The open air just over the ground here, or null if it's no place for an egg. */
	private static @Nullable BlockPos outdoors(ServerLevel level, int x, int z) {
		if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return null;
		}
		BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
		BlockState below = level.getBlockState(pos.below());
		BlockState here = level.getBlockState(pos);
		boolean clear = here.isAir() || here.is(Blocks.SNOW) && here.getValue(SnowLayerBlock.LAYERS) == 1; // a dusting of snow
		for (int down = 2; down <= ROOM; down++) {
			if (level.getBlockState(pos.below(down)).isAir()) {
				return null; // a roof or a branch
			}
		}
		return clear && below.getFluidState().isEmpty() && below.isFaceSturdy(level, pos.below(), Direction.UP)
				&& level.getWorldBorder().isWithinBounds(pos) ? pos : null;
	}

	/** How many of the blocks round it have something in them to hide beside. */
	private static int cover(ServerLevel level, BlockPos pos) {
		int n = 0;
		for (BlockPos beside : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
			n += level.getBlockState(beside).isAir() ? 0 : 1;
		}
		return Math.min(n, 5); // but not down a hole
	}

	/** Puts the Bunny where this player might spot him. False if there's nowhere, or they're not out of doors. */
	public static boolean glimpse(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD || !level.canSeeSky(player.blockPosition().above())) {
			return false;
		}
		RandomSource random = level.getRandom();
		for (int go = 0; go < 30; go++) {
			// Ahead of them, more or less.
			double turn = Math.toRadians(player.getYRot() + (random.nextDouble() - 0.5) * 80), far = 20 + random.nextInt(10);
			BlockPos pos = outdoors(level, player.getBlockX() - (int) (Math.sin(turn) * far), player.getBlockZ() + (int) (Math.cos(turn) * far));
			if (pos == null || Math.abs(pos.getY() - player.getBlockY()) > UP_AND_DOWN || !level.getBlockState(pos.above()).isAir()) {
				continue;
			}
			EasterBunny bunny = ModEntities.EASTER_BUNNY.create(level, EntitySpawnReason.EVENT);
			if (bunny != null) {
				bunny.goOut();
				bunny.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot() + 180, 0);
				bunny.setYHeadRot(player.getYRot() + 180);
				level.addFreshEntity(bunny);
				return true;
			}
		}
		return false;
	}

	/** An egg's been found: how many that makes, and a fanfare for the last. */
	static void found(ServerLevel level, ServerPlayer player, HiddenEggBlockEntity egg) {
		BunnyData.Hunt hunt = player.getUUID().equals(egg.owner()) ? BunnyData.get(level.getServer()).found(player.getUUID()) : null;
		boolean all = hunt != null && hunt.found() == hunt.hidden();
		if (hunt != null) {
			player.sendOverlayMessage(all ? Component.translatable("message.easter.egg.all", hunt.hidden()) : Component.translatable("message.easter.egg.found", hunt.found(), hunt.hidden()));
		}
		level.playSound(null, player.blockPosition(), all ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, all ? 1.3F : 1);
	}
}
