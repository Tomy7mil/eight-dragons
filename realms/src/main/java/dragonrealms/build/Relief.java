package dragonrealms.build;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

/** The hills of a world that has not been made yet. Asks for many heights at once, which is far quicker than one after another. */
final class Relief implements Land.Ground {
    /** the quick guess of the game lies about so much too low */
    private static final int BIAS = 12;
    private final ChunkGenerator generator;
    private final RandomState state;
    private final LevelHeightAccessor world;

    Relief(ChunkGenerator generator, RandomState state, LevelHeightAccessor world) {
        this.generator = generator;
        this.state = state;
        this.world = world;
    }

    @Override
    public int at(int x, int z) {
        return this.generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, this.world, this.state);
    }

    private NoiseRouter router() {
        return this.generator instanceof NoiseBasedChunkGenerator noise ? noise.generatorSettings().value().noiseRouter() : null;
    }

    @Override
    public int[] guess(int x0, int z0, int n, int step) {
        NoiseRouter router = this.router();
        if (router == null) return this.grid(x0, z0, n, step);
        int[] out = new int[n * n];
        DensitySampler.Bound sampler = this.state.samplersWithContext(SamplerContext.builder().enableCaches().build()).get(router.chunkSurfaceLevel());
        try (var buffer = sampler.sampleVolume(new DensityVolume(n, 1, n, x0, 0, z0, step, 1, step))) {
            for (int i = 0; i < out.length; i++) out[i] = Math.round(buffer.get(i)) + BIAS;
        }
        return out;
    }

    @Override
    public int[] grid(int x0, int z0, int n, int step) {
        NoiseRouter router = this.router();
        if (router == null) return Land.Ground.super.grid(x0, z0, n, step);
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int y : this.guess(x0, z0, n, step)) {
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        low = Math.max(this.world.getMinY(), Math.floorDiv(low - 36, 8) * 8);
        high = Math.min(this.world.getMaxY(), high + 44);
        int tall = Math.max(4, (high - low) / 4 + 1);
        int[] out = new int[n * n];
        DensityVolume volume = new DensityVolume(n, tall, n, x0, low, z0, step, 4, step);
        DensitySampler.Bound sampler = this.state.samplersWithContext(SamplerContext.builder().enableCaches().build()).get(router.finalDensity());
        try (var buffer = sampler.sampleVolume(volume)) {
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                int k = tall - 1;
                while (k >= 0 && buffer.get(volume.indexUnchecked(i, k, j)) <= 0) k--;
                if (k < 0 || k == tall - 1) {
                    out[i * n + j] = this.at(x0 + i * step, z0 + j * step);
                    continue;
                }
                float here = buffer.get(volume.indexUnchecked(i, k, j)), over = buffer.get(volume.indexUnchecked(i, k + 1, j));
                int up = 0;
                while (up < 3 && here + (over - here) * (up + 1) / 4 > 0) up++;
                out[i * n + j] = low + k * 4 + up;
            }
        }
        return out;
    }
}
