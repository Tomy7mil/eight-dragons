package dragonrealms.map;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Says what the land is like, sheet by sheet, by asking the generator for its climate only: no chunk is loaded or made for it, and it may be done in any thread.
 * A sheet is as big as a region file, 512 blocks, and has a cell for every 8.
 */
final class Surveyor {
    static final int CELLS = 64, CELL = 8;

    private final Climate.Sampler sampler;
    private final MultiNoiseBiomeSource noise;
    private final NoiseBiomeResolver other;
    private final int level;
    private final Map<Holder<Biome>, Byte> known = new IdentityHashMap<>();

    Surveyor(ServerLevel level) {
        var source = level.getChunkSource();
        var biomes = source.getGenerator().getBiomeSource();
        this.sampler = source.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build());
        this.noise = biomes instanceof MultiNoiseBiomeSource n ? n : null;
        this.other = biomes.createResolver(this.sampler);
        this.level = level.dimensionType().hasCeiling() ? 40 : source.getGenerator().getSeaLevel();
    }

    private byte ground(Holder<Biome> biome) {
        return this.known.computeIfAbsent(biome, b -> (byte) Ground.of(b.unwrapKey().map(k -> k.identifier().getPath()).orElse("")).ordinal());
    }

    /** @return the ground of every cell, x first, and then how high it is, a step for every two blocks from 0 on */
    byte[] sheet(int rx, int rz) {
        byte[] out = new byte[CELLS * CELLS * 2];
        int x0 = rx * CELLS * CELL + CELL / 2, z0 = rz * CELLS * CELL + CELL / 2;
        if (this.noise == null) {
            for (int i = 0; i < CELLS; i++) for (int j = 0; j < CELLS; j++) {
                out[i * CELLS + j] = this.ground(this.other.getNoiseBiome(QuartPos.fromBlock(x0 + i * CELL), QuartPos.fromBlock(this.level), QuartPos.fromBlock(z0 + j * CELL)));
                out[CELLS * CELLS + i * CELLS + j] = (byte) 32;
            }
            return out;
        }
        DensityVolume volume = new DensityVolume(CELLS, 1, CELLS, x0, this.level, z0, CELL, CELL, CELL);
        DensityBuffer[] all = new DensityBuffer[6];
        var parts = new net.minecraft.world.level.levelgen.densityfunction.DensitySampler.Bound[]{this.sampler.temperature(), this.sampler.humidity(), this.sampler.continentalness(), this.sampler.erosion(), this.sampler.depth(), this.sampler.weirdness()};
        for (int k = 0; k < 6; k++) parts[k].sampleVolume(all[k] = DensityBuffer.createUnpooled(volume.size()), volume);
        for (int i = 0; i < CELLS; i++) for (int j = 0; j < CELLS; j++) {
            int at = volume.indexUnchecked(i, 0, j);
            float depth = all[4].get(at);
            // at depth 0 one stands on the ground: no caves on the map
            out[i * CELLS + j] = this.ground(this.noise.getNoiseBiome(Climate.target(all[0].get(at), all[1].get(at), all[2].get(at), all[3].get(at), 0, all[5].get(at))));
            // it gets less by one for every 128 blocks upwards
            out[CELLS * CELLS + i * CELLS + j] = (byte) Math.clamp(Math.round((this.level + depth * 128) / 2), 0, 160);
        }
        return out;
    }
}
