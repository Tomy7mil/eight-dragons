package dragonaether.mob;

import dragonaether.DragonAether;
import dragonaether.block.Ground;
import dragonaether.block.LiquidAether;
import dragonaether.item.Carried;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;


/** The wader that goes over the white sea on its snowshoes. With a saddle and a bud of dusk on a stick it carries somebody. Where it is warm it shivers and gets slow. */
public class Snowstrider extends Strider {
    private static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, DragonAether.id("snowstrider_food"));
    public Snowstrider(EntityType<? extends Snowstrider> type, Level level) {
        super(type, level);
        this.setPathfindingMalus(PathType.LAVA, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.65));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.4, i -> i.is(FOOD) || i.is(Carried.BUD_ON_A_STICK.get()), false));
        this.goalSelector.addGoal(4, new ToTheSea());
        this.goalSelector.addGoal(5, new FollowParentGoal(this, 1));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1, 60));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Snowstrider.class, 8));
    }

    private final class ToTheSea extends MoveToBlockGoal {
        ToTheSea() {
            super(Snowstrider.this, 1, 8, 2);
        }

        @Override
        public BlockPos getMoveToTarget() {
            return this.blockPos;
        }

        @Override
        public boolean canContinueToUse() {
            return !Snowstrider.this.wades() && this.isValidTarget(Snowstrider.this.level(), this.blockPos);
        }

        @Override
        public boolean canUse() {
            return !Snowstrider.this.wades() && super.canUse();
        }

        @Override
        public boolean shouldRecalculatePath() {
            return this.tryTicks % 20 == 0;
        }

        @Override
        protected boolean isValidTarget(LevelReader level, BlockPos pos) {
            return level.getFluidState(pos).is(LiquidAether.TAG) && level.getBlockState(pos.above()).isAir();
        }
    }

    // ---- on the sea

    private boolean wades() {
        return this.level().getFluidState(this.blockPosition()).is(LiquidAether.TAG) || this.level().getFluidState(this.getOnPos()).is(LiquidAether.TAG);
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(LiquidAether.TAG);
    }

    /** Shivering, for this one. The parent asks for fire; here only the cold counts. */
    @Override
    public void setSuffocating(boolean ignored) {
        boolean cold = this.wades() || this.level().getBiome(this.blockPosition()).value().coldEnoughToSnow(this.blockPosition(), this.level().getSeaLevel()) && !DragonAether.here(this.level()) || this.getInBlockState().is(BlockTags.ICE) || this.getBlockStateOn().is(BlockTags.ICE) || this.getBlockStateOn().is(BlockTags.SNOW) || this.getBlockStateOn().is(Ground.RIME.get());
        if (cold == this.isSuffocating()) super.setSuffocating(!cold);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().getFluidState(this.blockPosition()).is(LiquidAether.TAG)) return;
        if (CollisionContext.of(this).isAbove(this.getLiquidCollisionShape(), this.blockPosition(), true) && !this.level().getFluidState(this.blockPosition().above()).is(LiquidAether.TAG)) this.setOnGround(true);
        else this.setDeltaMovement(this.getDeltaMovement().scale(0.5).add(0, 0.05, 0));
        this.resetFallDistance();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            public boolean isStableDestination(BlockPos pos) {
                return this.level.getFluidState(pos).is(LiquidAether.TAG) || super.isStableDestination(pos);
            }
        };
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).is(LiquidAether.TAG) ? 10 : this.wades() ? Float.NEGATIVE_INFINITY : 0;
    }

    @Override
    public boolean isSensitiveToWater() {
        return false;
    }

    // ---- friends

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.isSaddled() && this.getFirstPassenger() instanceof Player player && player.isHolding(Carried.BUD_ON_A_STICK.get()) ? player : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !this.isVehicle();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FOOD);
    }

    @Override
    public @Nullable Snowstrider getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return Creatures.SNOWSTRIDER.get().create(level, EntitySpawnReason.BREEDING);
    }

    /** As the other ones: now and then somebody dead sits on it who has forgotten how to get off, or a small one. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData data) {
        if (this.isBaby()) return super.finalizeSpawn(level, difficulty, reason, data);
        RandomSource random = level.getRandom();
        if (random.nextInt(30) == 0 && level.getLevel().isSpawningMonsters()) {
            Mob rider = Creatures.ZOMBIFIED_COWLING.get().create(level.getLevel(), EntitySpawnReason.JOCKEY);
            if (rider != null) {
                data = this.carry(level, difficulty, rider, new Zombie.ZombieGroupData(Zombie.getSpawnAsBabyOdds(random), false));
                rider.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Carried.BUD_ON_A_STICK.get()));
                this.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                this.setGuaranteedDrop(EquipmentSlot.SADDLE);
            }
        } else if (random.nextInt(10) == 0) {
            AgeableMob rider = Creatures.SNOWSTRIDER.get().create(level.getLevel(), EntitySpawnReason.JOCKEY);
            if (rider != null) {
                rider.setAge(-24000);
                data = this.carry(level, difficulty, rider, null);
            }
        } else data = new AgeableMob.AgeableMobGroupData(0.5F);
        // not once more what the parent would put on it: the dice have been thrown
        AgeableMob.AgeableMobGroupData group = (AgeableMob.AgeableMobGroupData) data;
        if (group == null) return null;
        if (group.isShouldSpawnBaby() && group.getGroupSize() > 0 && random.nextFloat() <= group.getBabySpawnChance()) this.setAge(-24000);
        group.increaseGroupSizeByOne();
        return data;
    }

    private SpawnGroupData carry(ServerLevelAccessor level, DifficultyInstance difficulty, Mob rider, @Nullable SpawnGroupData data) {
        rider.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0);
        rider.finalizeSpawn(level, difficulty, EntitySpawnReason.JOCKEY, data);
        rider.startRiding(this, true, false);
        return new AgeableMob.AgeableMobGroupData(0);
    }

    // ---- its voice, and those of older worlds

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        super.playSound(Kin.voice(sound), volume, pitch);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("twin", true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        Kin.renew(this, input);
    }

    /** Out on the sea, with air over it. */
    static boolean spawns(EntityType<? extends Snowstrider> type, net.minecraft.world.level.LevelAccessor level, EntitySpawnReason reason, BlockPos pos, net.minecraft.util.RandomSource random) {
        BlockPos.MutableBlockPos at = pos.mutable();
        do at.move(net.minecraft.core.Direction.UP);
        while (level.getFluidState(at).is(LiquidAether.TAG));
        return level.getBlockState(at).isAir();
    }
}
