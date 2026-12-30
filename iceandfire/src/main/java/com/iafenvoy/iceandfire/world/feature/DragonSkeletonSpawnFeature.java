package com.iafenvoy.iceandfire.world.feature;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.uranus.util.RandomHelper;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.chunk.ChunkGenerator;

import java.util.function.Supplier;

public class DragonSkeletonSpawnFeature implements Feature {
    // One feature type per dragon; the entity type is resolved lazily when placing.
    public static final DragonSkeletonSpawnFeature FIRE = new DragonSkeletonSpawnFeature(IafEntities.FIRE_DRAGON);
    public static final DragonSkeletonSpawnFeature ICE = new DragonSkeletonSpawnFeature(IafEntities.ICE_DRAGON);
    public static final DragonSkeletonSpawnFeature LIGHTNING = new DragonSkeletonSpawnFeature(IafEntities.LIGHTNING_DRAGON);
    public static final MapCodec<DragonSkeletonSpawnFeature> FIRE_CODEC = MapCodec.unit(() -> FIRE);
    public static final MapCodec<DragonSkeletonSpawnFeature> ICE_CODEC = MapCodec.unit(() -> ICE);
    public static final MapCodec<DragonSkeletonSpawnFeature> LIGHTNING_CODEC = MapCodec.unit(() -> LIGHTNING);
    protected final Supplier<? extends EntityType<? extends DragonBaseEntity>> dragonType;

    private DragonSkeletonSpawnFeature(Supplier<? extends EntityType<? extends DragonBaseEntity>> dt) {
        this.dragonType = dt;
    }

    @Override
    public MapCodec<DragonSkeletonSpawnFeature> codec() {
        return this == ICE ? ICE_CODEC : this == LIGHTNING ? LIGHTNING_CODEC : FIRE_CODEC;
    }

    @Override
    public boolean place(WorldGenLevel world, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        BlockPos pos = world.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR_WG, origin.offset(8, 0, 8));
        if (IafCommonConfig.INSTANCE.dragon.generateSkeletons.getValue() && random.nextDouble() < IafCommonConfig.INSTANCE.dragon.generateSkeletonChance.getValue()) {
            DragonBaseEntity dragon = this.dragonType.get().create(world.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            assert dragon != null;
            dragon.setPos(pos.getX() + 0.5F, pos.getY() + 1, pos.getZ() + 0.5F);
            int age = 10 + random.nextInt(100);
            dragon.growDragon(age);
            dragon.modelDeadProgress = 20;
            dragon.setModelDead(true);
            dragon.setDeathStage(age / 10);
            dragon.setYRot(random.nextInt(360));
            dragon.setVariant(RandomHelper.randomOne(dragon.dragonType.colors()).getName());
            world.addFreshEntity(dragon);
        }
        return true;
    }
}
