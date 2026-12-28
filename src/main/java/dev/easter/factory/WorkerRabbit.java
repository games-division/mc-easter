// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.
package dev.easter.factory;

import dev.easter.calendar.EasterDate;
import dev.easter.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * One of the Easter Bunny's helpers: an upright rabbit in an apron, with one job and one place to do it. It never
 * comes to harm, and it walks back if something moves it. A carrot gets you an egg off the line, now and then.
 */
public class WorkerRabbit extends PathfinderMob {
	public enum Job { PICK, TIP, PAINT, PACK, CARRY, CHECK }

	public static final int COATS = 4;
	/** How far from its post a carrier wanders. */
	private static final int ROUND = 9;
	/** Between one egg and the next, for carrots. */
	private static final int EGG_EVERY = 20 * 60 * 20;

	private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(WorkerRabbit.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(WorkerRabbit.class, EntityDataSerializers.INT);
	/** Asleep on the job: Easter Monday. */
	private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(WorkerRabbit.class, EntityDataSerializers.BOOLEAN);

	private Direction facing = Direction.NORTH;
	private long nextEgg;

	public WorkerRabbit(EntityType<? extends WorkerRabbit> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1);
	}

	/** Gives it a job, at this spot. */
	public void employ(BlockPos post, Job job, Direction facing, int coat) {
		this.facing = facing;
		entityData.set(JOB, job.ordinal());
		entityData.set(COAT, coat);
		setHomeTo(post, job == Job.CARRY ? ROUND : 1);
		snapTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, facing.toYRot(), 0);
		setYBodyRot(facing.toYRot());
		setYHeadRot(facing.toYRot());
	}

	public Job job() {
		return Job.values()[Math.floorMod(entityData.get(JOB), Job.values().length)];
	}

	public int coat() {
		return Math.floorMod(entityData.get(COAT), COATS);
	}

	public boolean resting() {
		return entityData.get(RESTING);
	}

	private boolean roams() {
		return job() == Job.CARRY;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new WorkGoal());
		goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
		goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.9, 0.03F) {
			@Override
			public boolean canUse() {
				return roams() && !resting() && super.canUse();
			}
		});
		goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 5));
		goalSelector.addGoal(5, new RandomLookAroundGoal(this));
	}

	/** Stay at the post, facing the work; walk back if it's been moved. */
	private final class WorkGoal extends Goal {
		@Override
		public boolean canUse() {
			return hasHome() && !roams() && position().distanceToSqr(Vec3.atBottomCenterOf(getHomePosition())) > 0.3;
		}

		@Override
		public boolean canContinueToUse() {
			return canUse() && !getNavigation().isDone();
		}

		@Override
		public void start() {
			BlockPos post = getHomePosition();
			if (!getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1) || distanceToSqr(Vec3.atBottomCenterOf(post)) < 1.5) {
				getMoveControl().setWantedPosition(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1);
			}
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (tickCount % 40 == 1) {
			entityData.set(RESTING, EasterDate.mood() == EasterDate.Mood.RESTING);
		}
		if (hasHome() && !roams() && getNavigation().isDone()) {
			setYRot(facing.toYRot());
			setYBodyRot(facing.toYRot());
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(JOB, 0);
		builder.define(COAT, 0);
		builder.define(RESTING, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput out) {
		super.addAdditionalSaveData(out);
		out.putInt("job", entityData.get(JOB));
		out.putInt("coat", coat());
		out.putInt("facing", facing.get2DDataValue());
		out.putLong("next_egg", nextEgg);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput in) {
		super.readAdditionalSaveData(in);
		entityData.set(JOB, in.getIntOr("job", 0));
		entityData.set(COAT, in.getIntOr("coat", 0));
		facing = Direction.from2DDataValue(in.getIntOr("facing", 0));
		nextEgg = in.getLongOr("next_egg", 0);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(Items.CARROT)) {
			return super.mobInteract(player, hand);
		}
		if (level() instanceof ServerLevel level) {
			stack.consume(1, player);
			level.sendParticles(ParticleTypes.HEART, getX(), getY(1.1), getZ(), 4, 0.3, 0.2, 0.3, 0);
			playSound(SoundEvents.GENERIC_EAT.value(), 1, 1.2F);
			if (level.getGameTime() >= nextEgg) {
				nextEgg = level.getGameTime() + EGG_EVERY;
				BehaviorUtils.throwItem(this, ModItems.wrapped(ModItems.CHOCOLATE_EGGS.get(random.nextInt(ModItems.CHOCOLATE_EGGS.size())), random.nextInt(EggLine.FOILS), 1), player.position());
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Nothing hurts it, but for creative players and falling out of the world. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return (source.isCreativePlayer() || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, amount);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return roams() && super.isPushable();
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return resting() ? null : SoundEvents.RABBIT_AMBIENT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}
}
