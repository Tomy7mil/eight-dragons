package dragonaether.block;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.effect.Colds;
import dragonaether.effect.Frost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A fire that takes the heat away. It never spreads; on the stone of the Aether it burns for ever, elsewhere it goes out after a while. */
public class WhiteFireBlock extends Block {
    public static final TagKey<Block> FEEDS = TagKey.create(Registries.BLOCK, DragonAether.id("white_fire_base"));
    private static final VoxelShape SHAPE = Block.column(16, 0, 1);

    public WhiteFireBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbour, BlockState neighbourState, RandomSource random) {
        return this.canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.getBlockState(pos.below()).is(FEEDS)) level.scheduleTick(pos, this, 300 + level.getRandom().nextInt(300));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos.below()).is(FEEDS)) return;
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.2F, 1.8F);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        effects.apply(InsideBlockEffectType.EXTINGUISH);
        effects.runAfter(InsideBlockEffectType.EXTINGUISH, e -> {
            if (!(e.level() instanceof ServerLevel server) || !(e instanceof LivingEntity who)) return;
            Frost.stand(who);
            Colds.bite(server, who, 1);
        });
    }

    /** Whoever is afraid of fire is afraid of this one. */
    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.entity.@org.jspecify.annotations.Nullable Mob mob) {
        return PathType.FIRE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(30) == 0) level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, Content.WHITE_FIRE.get(), SoundSource.BLOCKS, 0.7F + random.nextFloat() * 0.4F, random.nextFloat() * 0.5F + 0.8F, false);
        if (random.nextInt(3) == 0) level.addParticle(Content.RISING_SNOW.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.4 + random.nextDouble() * 0.6, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }
}
