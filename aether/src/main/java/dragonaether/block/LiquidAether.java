package dragonaether.block;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.Voices;
import dragonaether.effect.Colds;
import dragonaether.effect.Frost;
import dragonaether.item.Carried;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundAction;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Air so cold that it flows. It shines, it smokes, and it is as deadly as lava; but what falls into it is not burnt, it only floats there. */
public final class LiquidAether extends BaseFlowingFluid {
    public static final TagKey<Fluid> TAG = TagKey.create(Registries.FLUID, DragonAether.id("liquid_aether"));
    public static final DeferredHolder<Fluid, LiquidAether> SOURCE = Content.FLUIDS.register("liquid_aether", () -> new LiquidAether(properties()));

    private LiquidAether(Properties properties) {
        super(properties, Works.LIQUID);
    }

    private static Properties properties() {
        return Properties.of().bucketItem(ResourceKey.create(Registries.ITEM, DragonAether.id("liquid_aether_bucket"))).soundEvent(SoundEvents.BUCKET_FILL_POWDER_SNOW).explosionResistance(100).drag(0.55F).fogType(FogType.POWDER_SNOW).fallDistanceMultiplier(0.5F)
                .descriptionId("block." + DragonAether.ID + ".liquid_aether").canPushEntity(true).canDrown(false).canExtinguish(true).supportsBoating(false).lightEmission(15).pathType(PathType.LAVA).adjacentPathType(null).canHydrate(false);
    }

    /** When everything is registered: what it does to the other fluids. */
    public static void meets() {
        FluidInteractionRegistry.addInteraction(SOURCE.get(), new FluidInteractionRegistry.InteractionInformation(Fluids.WATER, s -> (s.isSource() ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState()));
        FluidInteractionRegistry.addInteraction(SOURCE.get(), new FluidInteractionRegistry.InteractionInformation(Fluids.LAVA, s -> s.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Ground.WHITESTONE.get().defaultBlockState()));
    }

    @Override
    public @org.jspecify.annotations.Nullable SoundEvent getSound(SoundAction action) {
        return action == SoundActions.BUCKET_EMPTY ? Voices.named("item.bucket.empty_liquid_aether") : super.getSound(action);
    }

    private static boolean fast(LevelReader level) {
        return level instanceof Level here && DragonAether.here(here);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return fast(level) ? 4 : 2;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return fast(level) ? 1 : 2;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return fast(level) ? 10 : 30;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState other, Direction direction) {
        return false;
    }

    /** What grows is swallowed, as lava does it, and leaves nothing that would float about for ever; what somebody has put there falls off as in water. */
    @Override
    protected void spreadTo(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState target) {
        if (state.getBlock() instanceof VegetationBlock || state.getBlock() instanceof GrowingPlantBlock) level.destroyBlock(pos, false);
        super.spreadTo(level, pos, level.getBlockState(pos), direction, target);
    }

    @Override
    protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects) {
        effects.apply(InsideBlockEffectType.EXTINGUISH);
        effects.runAfter(InsideBlockEffectType.EXTINGUISH, LiquidAether::embrace);
    }

    /** As often and as hard as lava, and the frost stays on one as long as the fire of lava does. */
    private static void embrace(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !(entity instanceof LivingEntity who) || Colds.safe(who)) return;
        Frost.ignite(who, Frost.LAVA);
        if (who.hurtServer(level, Colds.source(level, Colds.LIQUID, null, null), 4) && !who.isSilent()) level.playSound(null, who.getX(), who.getY(), who.getZ(), Content.CHILL.get(), who.getSoundSource(), 0.6F, 1.6F + level.getRandom().nextFloat() * 0.4F);
    }

    @Override
    protected void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
        if (!level.getBlockState(pos.above()).isAir()) return;
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 1, z = pos.getZ() + random.nextDouble();
        if (random.nextInt(26) == 0) level.addParticle(Content.COLD_MIST.get(), x, y + 0.1, z, 0, 0.012, 0);
        if (random.nextInt(140) == 0) level.playLocalSound(x, y, z, Content.LIQUID_POP.get(), SoundSource.AMBIENT, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.3F, false);
        if (random.nextInt(220) == 0) level.playLocalSound(x, y, z, Content.LIQUID.get(), SoundSource.AMBIENT, 0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
    }
}
