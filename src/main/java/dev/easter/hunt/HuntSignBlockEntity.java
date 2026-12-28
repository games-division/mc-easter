// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.hunt;

import dev.easter.bunny.HiddenEggBlockEntity;
import dev.easter.registry.ModBlockEntities;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** An egg hunt: its settings, where its eggs are, and who's found them. Where the eggs are is never told to players' games. */
public class HuntSignBlockEntity extends BlockEntity {
	public enum Phase { HIDING, ON, OVER }

	public static final List<Integer> MINUTES = List.of(2, 5, 10, 15, 20, 30), RADII = List.of(16, 24, 32, 48);
	/** How far above and below the sign a hunt goes, and how far outside it people are still told about it. */
	private static final int UP_AND_DOWN = 32, NEARBY = 16;
	private static final int EDGE_TICKS = 200, LISTED = 5;

	private Phase phase = Phase.HIDING;
	private int minutes = 5, radius = 24;
	private @Nullable UUID owner;
	/** When it ends, in game time. */
	private long ends;
	private final Set<BlockPos> eggs = new LinkedHashSet<>();
	/** How many there are still to find, as players' games don't have {@link #eggs}. Once it's over, how many never were, even if they're picked up since. */
	private int left;
	private final HuntScores scores = new HuntScores();

	private @Nullable ServerBossEvent bar;
	private @Nullable ServerPlayer edgeFor;
	private int edgeTicks;

	public HuntSignBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HUNT_SIGN, pos, state);
	}

	public Phase phase() {
		return phase;
	}

	public int minutes() {
		return minutes;
	}

	public int radius() {
		return radius;
	}

	/** Eggs still hidden or, once it's over, never found. */
	public int left() {
		return left;
	}

	public HuntScores scores() {
		return scores;
	}

	public int secondsLeft() {
		return level == null ? 0 : (int) Math.max(0, (ends - level.getGameTime() + 19) / 20);
	}

	public static String clock(int seconds) {
		return seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60;
	}

	/** Whether this player may set it up: whoever placed it, and ops. */
	public boolean runBy(Player player) {
		return owner == null || owner.equals(player.getUUID()) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	public boolean covers(BlockPos pos) {
		return near(pos, 0);
	}

	private boolean near(BlockPos pos, int more) {
		double x = pos.getX() - worldPosition.getX(), z = pos.getZ() - worldPosition.getZ(), far = radius + more;
		return x * x + z * z <= far * far && Math.abs(pos.getY() - worldPosition.getY()) <= UP_AND_DOWN + more;
	}

	void placedBy(ServerPlayer player) {
		owner = player.getUUID();
		showEdge(player);
		changed();
	}

	void set(int minutes, int radius) {
		if (phase != Phase.ON && MINUTES.contains(minutes) && RADII.contains(radius)) {
			this.minutes = minutes;
			this.radius = radius;
			changed();
		}
	}

	/** An egg's been hidden there. Returns how many that makes. */
	int hidden(BlockPos pos) {
		phase = Phase.HIDING;
		check();
		eggs.add(pos.immutable());
		changed();
		return left;
	}

	/** Why this player can't have an egg now, or null if they can. */
	public @Nullable String refuses(Player player, @Nullable UUID hider) {
		boolean theirs = player.getUUID().equals(hider);
		return switch (phase) {
			case HIDING -> theirs || runBy(player) ? null : "wait";
			case ON -> theirs ? "yours" : null;
			case OVER -> null;
		};
	}

	/** One's been picked up: it only counts while the hunt's on. */
	public void taken(ServerPlayer player, BlockPos pos) {
		if (!eggs.remove(pos)) {
			return;
		}
		if (phase == Phase.ON) {
			int n = scores.add(player.getUUID(), player.getGameProfile().name());
			player.sendOverlayMessage(Component.translatable("message.easter.hunt.found", n, eggs.size()));
			if (eggs.isEmpty()) {
				finish();
			}
		}
		changed();
	}

	/** Starts the hunt, or stops it early. */
	void bell(ServerPlayer player) {
		if (phase == Phase.ON) {
			finish();
			return;
		}
		check();
		if (eggs.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.easter.hunt.none"));
			changed();
			return;
		}
		phase = Phase.ON;
		scores.clear();
		ends = level.getGameTime() + minutes * 60L * 20;
		tell(Component.translatable("message.easter.hunt.start", eggs.size(), minutes).withStyle(ChatFormatting.LIGHT_PURPLE));
		changed();
		ring(1);
	}

	private void ring(float pitch) {
		if (level instanceof ServerLevel server) {
			for (ServerPlayer player : around(server)) {
				server.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, pitch);
			}
		}
	}

	private List<ServerPlayer> around(ServerLevel server) {
		return server.players().stream().filter(p -> near(p.blockPosition(), NEARBY)).toList();
	}

	private void tell(Component line) {
		if (level instanceof ServerLevel server) {
			around(server).forEach(player -> player.sendSystemMessage(line));
		}
	}

	private void finish() {
		left = eggs.size();
		phase = Phase.OVER;
		noBar();
		Hunts.on(this, false);
		changed();
		tell(Component.translatable(left == 0 ? "message.easter.hunt.over.all" : "message.easter.hunt.over", left).withStyle(ChatFormatting.LIGHT_PURPLE));
		List<HuntScores.Score> list = scores.list();
		for (int i = 0; i < Math.min(LISTED, list.size()); i++) {
			tell(Component.translatable("message.easter.hunt.place", scores.place(i), list.get(i).name(), list.get(i).eggs())
					.withStyle(scores.place(i) == 1 ? ChatFormatting.GOLD : ChatFormatting.WHITE));
		}
		ring(1.4F);
		if (level instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 30, 0.6, 0.5, 0.6, 0);
		}
	}

	/** Forgets eggs that aren't there any more. */
	private void check() {
		eggs.removeIf(pos -> level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof HiddenEggBlockEntity egg && worldPosition.equals(egg.sign())));
	}

	void tick() {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		if (edgeTicks > 0 && edgeTicks-- % 10 == 0) {
			drawEdge(server);
		}
		if (phase != Phase.ON) {
			return;
		}
		Hunts.on(this, true);
		if (server.getGameTime() % 20 == 0 || server.getGameTime() >= ends) {
			int before = eggs.size();
			check();
			if (eggs.size() != before) {
				changed();
			}
			if (eggs.isEmpty() || server.getGameTime() >= ends) {
				finish();
				return;
			}
			showBar(server);
		}
	}

	private void showBar(ServerLevel server) {
		if (bar == null) {
			bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.PINK, BossEvent.BossBarOverlay.PROGRESS);
		}
		int found = scores.total();
		bar.setName(Component.translatable("message.easter.hunt.bar", found, found + eggs.size(), clock(secondsLeft())));
		bar.setProgress(Math.clamp((ends - server.getGameTime()) / (minutes * 1200F), 0, 1));
		List<ServerPlayer> here = around(server);
		for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
			if (!here.contains(player)) {
				bar.removePlayer(player);
			}
		}
		here.forEach(bar::addPlayer);
	}

	private void noBar() {
		if (bar != null) {
			bar.removeAllPlayers();
			bar = null;
		}
	}

	/** Shows one player where the hunt's edge is, for a while. */
	void showEdge(ServerPlayer player) {
		edgeFor = player;
		edgeTicks = EDGE_TICKS;
	}

	private void drawEdge(ServerLevel server) {
		if (edgeFor == null || edgeFor.isRemoved() || edgeFor.level() != server) {
			edgeTicks = 0;
			return;
		}
		int points = radius * 4;
		for (int i = 0; i < points; i++) {
			double turn = Math.PI * 2 * i / points, x = worldPosition.getX() + 0.5 + Math.cos(turn) * radius, z = worldPosition.getZ() + 0.5 + Math.sin(turn) * radius;
			BlockPos ground = ground(server, BlockPos.containing(x, worldPosition.getY(), z));
			if (ground != null) {
				server.sendParticles(edgeFor, ParticleTypes.HAPPY_VILLAGER, true, false, x, ground.getY() + 0.4, z, 1, 0, 0.15, 0, 0);
			}
		}
	}

	/** The open air over the ground nearest this height, so it works in caverns as well. */
	private static @Nullable BlockPos ground(ServerLevel server, BlockPos pos) {
		if (!server.isLoaded(pos)) {
			return null;
		}
		for (int off = 0; off <= UP_AND_DOWN; off++) {
			for (BlockPos at : List.of(pos.above(off), pos.below(off))) {
				if (server.getBlockState(at).getCollisionShape(server, at).isEmpty() && !server.getBlockState(at.below()).getCollisionShape(server, at.below()).isEmpty()) {
					return at;
				}
			}
		}
		return null;
	}

	private void changed() {
		if (phase != Phase.OVER) {
			left = eggs.size();
		}
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Broken, or nobody's near enough for the game to keep it going: it carries on when they're back. */
	@Override
	public void setRemoved() {
		super.setRemoved();
		noBar();
		Hunts.on(this, false);
	}

	@Override
	protected void saveAdditional(ValueOutput out) {
		super.saveAdditional(out);
		out.putInt("phase", phase.ordinal());
		out.putInt("minutes", minutes);
		out.putInt("radius", radius);
		out.storeNullable("owner", UUIDUtil.CODEC, owner);
		out.putLong("ends", ends);
		out.putInt("left", left);
		out.store("scores", HuntScores.Score.CODEC.listOf(), scores.list());
		out.store("eggs", BlockPos.CODEC.listOf(), List.copyOf(eggs));
	}

	@Override
	protected void loadAdditional(ValueInput in) {
		super.loadAdditional(in);
		phase = Phase.values()[Math.floorMod(in.getIntOr("phase", 0), Phase.values().length)];
		minutes = in.getIntOr("minutes", 5);
		radius = in.getIntOr("radius", 24);
		owner = in.read("owner", UUIDUtil.CODEC).orElse(null);
		ends = in.getLongOr("ends", 0);
		left = in.getIntOr("left", 0);
		scores.set(in.read("scores", HuntScores.Score.CODEC.listOf()).orElse(List.of()));
		eggs.clear();
		in.read("eggs", BlockPos.CODEC.listOf()).ifPresent(eggs::addAll);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = saveWithoutMetadata(registries);
		tag.remove("eggs");
		return tag;
	}
}
