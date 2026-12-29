// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.bunny;

import dev.easter.calendar.EasterDate;
import dev.easter.factory.EggLine;
import dev.easter.registry.ModBlocks;
import dev.easter.registry.ModItems;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Easter Bunny (DESIGN section 3). At home in the Warren he potters about his garden and swaps carrots for treats;
 * on Easter Sunday he's out. Then he may be glimpsed above ground ({@link #out}): he bolts from anyone who comes near,
 * and is gone in a puff, leaving an egg behind. Nothing hurts him.
 */
public class EasterBunny extends PathfinderMob implements Merchant {
	/** An entity event (vanilla uses the low numbers). */
	private static final byte WAVE = 90;
	public static final int WAVE_TICKS = 40;
	private static final int GREET_AGAIN = 60 * 20;
	/** How far he goes from his garden gate. */
	private static final int GARDEN = 6;
	/** How long he's to be seen above ground, and how close he lets anyone get. */
	private static final int OUT_TICKS = 75 * 20;
	private static final double TOO_CLOSE = 5;
	private static final int RESTOCK = 24000;
	private static final int NOTEBOOK_PAGES = 4;

	/** Above ground on Easter Sunday, not at home. */
	private static final EntityDataAccessor<Boolean> OUT = SynchedEntityData.defineId(EasterBunny.class, EntityDataSerializers.BOOLEAN);

	private @Nullable Player customer;
	private @Nullable MerchantOffers offers;
	private long restockAt;
	private int waveTicks, greetIn, outTicks;
	/** Where he stands to draw, upstairs, and the desk he looks at. Null in Warrens from before he had one. */
	private @Nullable BlockPos studio, desk;
	private boolean called;

	public EasterBunny(EntityType<? extends EasterBunny> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		getNavigation().setCanOpenDoors(true);
	}

	/** The range is how far he can plan a walk: it's about 25 blocks from his garden, up the stairs, to his desk. */
	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1);
	}

	/** Sets him down in his garden, with a place to work. */
	public void settle(BlockPos garden, BlockPos studio, BlockPos desk) {
		this.studio = studio;
		this.desk = desk;
		setHomeTo(garden, GARDEN);
		snapTo(garden.getX() + 0.5, garden.getY(), garden.getZ() + 0.5, 0, 0);
	}

	/** Makes this the glimpse of him above ground. It's never saved. */
	public void goOut() {
		entityData.set(OUT, true);
	}

	public boolean out() {
		return entityData.get(OUT);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 14, 1.3, 1.7) {
			@Override
			public boolean canUse() {
				return out() && super.canUse();
			}
		});
		goalSelector.addGoal(1, new DrawGoal());
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8) {
			@Override
			public boolean canUse() {
				return customer == null && super.canUse();
			}

			@Override
			public boolean canContinueToUse() {
				return customer == null && super.canContinueToUse();
			}
		});
		goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(5, new RandomLookAroundGoal(this));
	}

	/** Sends him up to his desk now. False if he hasn't one, or he's busy. */
	public boolean work() {
		called = studio != null && !out() && !isInvisible();
		return called;
	}

	/** Every few minutes he goes in and up the stairs, draws for a while, and comes back out to his garden. */
	private final class DrawGoal extends Goal {
		private static final int DRAWING = 50 * 20, PATIENCE = 40 * 20;
		private int left, patience;
		private boolean back;

		DrawGoal() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (studio == null || out() || isInvisible() || customer != null) {
				return false;
			}
			back = getY() > studio.getY() - 2; // left up there, by a restart say
			return back || called || random.nextInt(reducedTickDelay(3 * 60 * 20)) == 0;
		}

		@Override
		public boolean canContinueToUse() {
			return !isInvisible() && !(back && atHome());
		}

		private boolean atHome() {
			return getHomePosition().distToCenterSqr(position()) < 6;
		}

		@Override
		public void start() {
			called = false;
			left = DRAWING;
			patience = PATIENCE;
		}

		@Override
		public void stop() {
			getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (customer != null) {
				getNavigation().stop();
				return;
			}
			BlockPos to = back ? getHomePosition() : studio;
			if (!back && Vec3.atBottomCenterOf(studio).distanceToSqr(position()) < 0.5) {
				getNavigation().stop();
				getLookControl().setLookAt(Vec3.atCenterOf(desk).add(0, 0.6, 0));
				if (left % 30 == 0 && level() instanceof ServerLevel level) {
					Vec3 at = Vec3.atBottomCenterOf(desk).add(0, 1.15, 0);
					int colour = ModItems.FOILS[random.nextInt(ModItems.FOILS.length)];
					level.sendParticles(new DustParticleOptions(colour, 0.7F), at.x, at.y, at.z, 4, 0.2, 0.05, 0.2, 0);
				}
				if (--left <= 0) {
					back = true;
					patience = PATIENCE;
				}
				return;
			}
			if (--patience <= 0) { // something's in the way
				if (back) {
					snapTo(getHomePosition().getX() + 0.5, getHomePosition().getY(), getHomePosition().getZ() + 0.5, getYRot(), 0);
				}
				back = true;
				patience = PATIENCE;
			} else if (getNavigation().isDone()) {
				getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0.9);
			}
		}
	}

	/** What's on his reading stand. */
	public static ItemStack notebook() {
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		List<Filterable<Component>> pages = IntStream.rangeClosed(1, NOTEBOOK_PAGES)
				.mapToObj(page -> Filterable.passThrough((Component) Component.translatable("book.easter.notebook." + page))).toList();
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Egg Designs"), "The Easter Bunny", 0, pages, true));
		return book;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		waveTicks = Math.max(0, waveTicks - 1);
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (out()) {
			if (++outTicks > OUT_TICKS || level.getNearestPlayer(this, TOO_CLOSE) != null) {
				vanish(level, outTicks <= OUT_TICKS);
			}
			return;
		}
		if (tickCount % 20 == 0) {
			boolean away = EasterDate.day() == EasterDate.Day.SUNDAY;
			if (away != isInvisible()) {
				setInvisible(away);
				setSilent(away);
				if (away) {
					setTradingPlayer(null);
				}
			}
			greetIn -= 20;
			if (!away && greetIn <= 0 && level.getNearestPlayer(this, 7) != null) {
				greetIn = GREET_AGAIN;
				waveTicks = WAVE_TICKS;
				level.broadcastEntityEvent(this, WAVE);
			}
		}
	}

	/** Gone in a puff. An egg is left for whoever got that close. */
	private void vanish(ServerLevel level, boolean caught) {
		level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 25, 0.4, 0.6, 0.4, 0.03);
		playSound(SoundEvents.RABBIT_JUMP, 1.5F, 0.7F);
		if (caught) {
			spawnAtLocation(level, ModItems.wrapped(ModItems.CHOCOLATE_EGGS.get(random.nextInt(EggLine.CHOCOLATES)), random.nextInt(EggLine.FOILS), 1 + random.nextInt(2)));
		}
		discard();
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == WAVE) {
			waveTicks = WAVE_TICKS;
		} else {
			super.handleEntityEvent(id);
		}
	}

	/** Ticks of the wave left, for drawing (0: not waving). */
	public float waveLeft(float partialTick) {
		return Math.max(0, waveTicks - partialTick);
	}

	// ---- swaps

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (out() || isInvisible() || !isAlive() || hand != InteractionHand.MAIN_HAND) {
			return super.mobInteract(player, hand);
		}
		if (!level().isClientSide() && customer == null) {
			setTradingPlayer(player);
			openTradingScreen(player, getDisplayName(), 1);
		}
		return InteractionResult.SUCCESS;
	}

	private static MerchantOffer swap(int carrots, ItemStack treat, int times) {
		return new MerchantOffer(new ItemCost(Items.CARROT, carrots), treat, times, 0, 0);
	}

	private static MerchantOffer swap(int carrots, ItemLike treat, int count, int times) {
		return swap(carrots, new ItemStack(treat, count), times);
	}

	/** Eggs, what they're made of, flowers, and things from the Warren that can't be made. */
	private static MerchantOffers stock(net.minecraft.util.RandomSource random) {
		MerchantOffers offers = new MerchantOffers();
		int foil = random.nextInt(EggLine.FOILS);
		for (var egg : ModItems.CHOCOLATE_EGGS) {
			offers.add(swap(3, ModItems.wrapped(egg, foil++, 2), 8));
		}
		offers.add(swap(2, Items.COCOA_BEANS, 4, 8));
		offers.add(swap(1, Items.PINK_TULIP, 2, 8));
		offers.add(swap(1, Items.ALLIUM, 2, 8));
		offers.add(swap(4, Items.CHERRY_SAPLING, 1, 4));
		offers.add(swap(8, ModBlocks.CONVEYOR, 4, 8));
		offers.add(swap(6, ModBlocks.SUNSTONE, 2, 8));
		offers.add(swap(6, ModBlocks.SKYSTONE, 2, 8));
		offers.add(swap(6, ModBlocks.CLOUDSTONE, 2, 8));
		return offers;
	}

	@Override
	public void setTradingPlayer(@Nullable Player player) {
		customer = player;
		if (player != null) {
			getNavigation().stop();
		}
	}

	@Override
	public @Nullable Player getTradingPlayer() {
		return customer;
	}

	@Override
	public MerchantOffers getOffers() {
		if (offers == null || !level().isClientSide() && level().getGameTime() >= restockAt) {
			offers = stock(random);
			restockAt = level().getGameTime() + RESTOCK;
		}
		return offers;
	}

	@Override
	public void overrideOffers(@Nullable MerchantOffers offers) {}

	@Override
	public void notifyTrade(MerchantOffer offer) {
		offer.increaseUses();
		playSound(getNotifyTradeSound(), 1, 1.2F);
		if (level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1), getZ(), 5, 0.4, 0.3, 0.4, 0);
		}
	}

	@Override
	public void notifyTradeUpdated(ItemStack stack) {}

	@Override
	public int getVillagerXp() {
		return 0;
	}

	@Override
	public void overrideXp(int xp) {}

	@Override
	public boolean showProgressBar() {
		return false;
	}

	@Override
	public SoundEvent getNotifyTradeSound() {
		return SoundEvents.RABBIT_AMBIENT;
	}

	@Override
	public boolean isClientSide() {
		return level().isClientSide();
	}

	@Override
	public boolean stillValid(Player player) {
		return customer == player && isAlive() && !isInvisible() && distanceToSqr(player) < 64;
	}

	// ---- the rest

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(OUT, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putLong("restock_at", restockAt);
		out.storeNullable("studio", BlockPos.CODEC, studio);
		out.storeNullable("desk", BlockPos.CODEC, desk);
		if (offers != null) {
			out.store("offers", MerchantOffers.CODEC, offers);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		restockAt = in.getLongOr("restock_at", 0);
		studio = in.read("studio", BlockPos.CODEC).orElse(null);
		desk = in.read("desk", BlockPos.CODEC).orElse(studio);
		offers = in.read("offers", MerchantOffers.CODEC).orElse(null);
	}

	@Override
	public boolean shouldBeSaved() {
		return !out() && super.shouldBeSaved();
	}

	/** While he's out for the day there's nobody there to click on or bump into. */
	@Override
	public boolean isPickable() {
		return (out() || !isInvisible()) && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return (source.isCreativePlayer() || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, amount);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.RABBIT_AMBIENT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 300;
	}

	@Override
	public float getVoicePitch() {
		return 0.7F;
	}
}
