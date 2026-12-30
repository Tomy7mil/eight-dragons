package dragonaether.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import dragonaether.block.Ground;
import dragonaether.block.Groves;
import dragonaether.block.Works;
import dragonaether.world.draw.Dice;
import dragonaether.world.draw.Pen;
import dragonaether.world.draw.Trees;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Locale;

/** What grows, stands and hangs in the Aether, one chunk at a time. The halls lie over one another as in the Nether, so everything looks for floors and vaults at any height. */
public record AetherFeature(Kind kind) implements Feature {
    public enum Kind implements StringRepresentable {
        STARSTONE, ICICLES, SNOW, WHITE_FIRE, DAWN_TREES, DUSK_TREES, DAWN_PLANTS, DUSK_PLANTS, WINGS, SPIRES;

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public static final ResourceKey<Biome> WASTES = biome("aether_wastes"), DAWN = biome("dawn_forest"), DUSK = biome("dusk_forest"), VALLEY = biome("anima_valley"), DELTAS = biome("ice_deltas");
    private static final MapCodec<AetherFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Kind.CODEC.fieldOf("kind").forGetter(AetherFeature::kind)).apply(i, AetherFeature::new));
    static final int SEA = 32, TOP = 154;

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, DragonAether.id(name));
    }

    public static void register(IEventBus bus) {
        DeferredRegister<MapCodec<? extends Feature>> types = DeferredRegister.create(Registries.FEATURE_TYPE, DragonAether.ID);
        types.register("aether", () -> CODEC);
        types.register(bus);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Hand h = new Hand(level, new Dice(random.nextLong()), origin.getX(), origin.getZ());
        switch (this.kind) {
            case STARSTONE -> starstone(h);
            case ICICLES -> icicles(h);
            case SNOW -> snow(h);
            case WHITE_FIRE -> fire(h);
            case DAWN_TREES -> trees(h, true);
            case DUSK_TREES -> trees(h, false);
            case DAWN_PLANTS -> plants(h, true);
            case DUSK_PLANTS -> plants(h, false);
            case WINGS -> wings(h);
            case SPIRES -> spires(h);
        }
        return true;
    }

    // ---- tools

    /** What it takes to put things into a chunk and those around it. */
    private static final class Hand implements Pen {
        final WorldGenLevel level;
        final Dice dice;
        final int x0, z0;
        private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        /** the nine chunks that may be looked at: asking them is much faster than asking the world */
        private final ChunkAccess[] around = new ChunkAccess[9];

        Hand(WorldGenLevel level, Dice dice, int x0, int z0) {
            this.level = level;
            this.dice = dice;
            this.x0 = x0;
            this.z0 = z0;
        }

        int x() {
            return this.x0 + this.dice.below(16);
        }

        int z() {
            return this.z0 + this.dice.below(16);
        }

        boolean near(int x, int z) {
            return x >= this.x0 - 16 && x < this.x0 + 32 && z >= this.z0 - 16 && z < this.z0 + 32;
        }

        private ChunkAccess chunk(int x, int z) {
            int i = ((x >> 4) - (this.x0 >> 4) + 1) * 3 + (z >> 4) - (this.z0 >> 4) + 1;
            ChunkAccess c = this.around[i];
            return c != null ? c : (this.around[i] = this.level.getChunk(x >> 4, z >> 4));
        }

        BlockState get(int x, int y, int z) {
            return !this.near(x, z) || y < 1 || y > 158 ? Blocks.BEDROCK.defaultBlockState() : this.chunk(x, z).getBlockState(this.p.set(x, y, z));
        }

        void lay(int x, int y, int z, BlockState state) {
            if (y > 5 && y < TOP && this.near(x, z)) this.level.setBlock(this.p.set(x, y, z), state, Block.UPDATE_CLIENTS);
        }

        @Override
        public void set(int x, int y, int z, String block) {
            this.lay(x, y, z, Palette.of(block));
        }

        @Override
        public void put(int x, int y, int z, String block) {
            if (this.get(x, y, z).isAir()) this.set(x, y, z, block);
        }

        /** The first firm block at or below a height that has air over it, or -1; under the sea there is none. */
        int floor(int x, int from, int z) {
            boolean air = false;
            for (int y = from; y >= SEA - 1; y--) {
                BlockState s = this.get(x, y, z);
                if (s.isAir()) air = true;
                else if (air) return wild(s) ? y : -1;
            }
            return -1;
        }

        /** What nobody has built: not even the cowlings, whose houses are of whitestone. */
        private static boolean wild(BlockState state) {
            return state.is(Ground.NATURAL) && !state.is(Ground.WHITESTONE.get());
        }

        /** The first block at or over a height that has air below it, or -1. */
        int vault(int x, int from, int z) {
            boolean air = false;
            for (int y = from; y < TOP; y++) {
                BlockState s = this.get(x, y, z);
                if (s.isAir()) air = true;
                else if (air) return wild(s) ? y : -1;
            }
            return -1;
        }

        /** how far up it is empty, from the block over a floor */
        int room(int x, int y, int z, int most) {
            int n = 0;
            while (n < most && this.get(x, y + n, z).isAir()) n++;
            return n;
        }

        boolean in(ResourceKey<Biome> biome, int x, int y, int z) {
            return this.level.getBiome(this.p.set(x, y, z)).is(biome);
        }
    }

    // ---- everywhere

    /** Clusters that hang from the vault and grow downwards and outwards, bigger the higher the hall is. */
    private static void starstone(Hand h) {
        for (int i = 0; i < 5; i++) {
            int x = h.x(), z = h.z(), y = h.vault(x, h.dice.between(SEA + 6, 140), z);
            if (y < 0) continue;
            BlockState star = Works.STARSTONE.get().defaultBlockState();
            int arms = h.dice.between(3, 7), size = h.dice.one(5) ? 9 : h.dice.between(3, 6);
            for (int a = 0; a < arms; a++) {
                double px = x + 0.5, py = y - 0.5, pz = z + 0.5, dx = h.dice.roll(-1, 1), dz = h.dice.roll(-1, 1);
                for (int k = 0; k < size; k++) {
                    int bx = Pen.floor(px), by = Pen.floor(py), bz = Pen.floor(pz);
                    if (h.get(bx, by, bz).isAir()) h.lay(bx, by, bz, star);
                    if (k < size / 2 && h.dice.one(2) && h.get(bx + 1, by, bz).isAir()) h.lay(bx + 1, by, bz, star);
                    px += dx * h.dice.roll(0.2, 1);
                    pz += dz * h.dice.roll(0.2, 1);
                    py -= h.dice.roll(0.2, 1);
                }
            }
        }
    }

    /** Fangs of ice below the vault: six sides, straight, and a point. */
    private static void icicles(Hand h) {
        int n = h.dice.between(1, 4);
        for (int i = 0; i < n; i++) {
            int x = h.x(), z = h.z(), y = h.vault(x, h.dice.between(SEA + 10, 140), z);
            if (y < 0) continue;
            int room = 0;
            while (room < 60 && h.get(x, y - 1 - room, z).isAir()) room++;
            if (room < 12) continue;
            for (int k = 0, group = h.dice.between(1, 4); k < group; k++) spear(h, x + h.dice.between(-3, 3), y + 1, z + h.dice.between(-3, 3), -1, h.dice.roll(4, Math.min(24, room * 0.5)) * (k == 0 ? 1 : 0.6), h.dice.roll(0.5, 1.9) * (k == 0 ? 1 : 0.6));
        }
    }

    private static void spear(Hand h, int x, int y, int z, int way, double length, double wide) {
        for (int k = 0; k <= length; k++) {
            double t = k / length, r = t < 0.55 ? wide * (1 - 0.3 * t) : wide * 0.835 * (1 - t) / 0.45;
            int w = (int) Math.ceil(r);
            for (int a = -w; a <= w; a++) for (int c = -w; c <= w; c++) if (Math.max(Math.abs(a), Math.abs(a) * 0.5 + Math.abs(c) * 0.866) <= r + 0.1) h.put(x + a, y + way * k, z + c, t > 0.6 && wide > 1.3 ? "minecraft:blue_ice" : "ice_column[axis=y]");
        }
    }

    /** Snow that has gathered in the hollows of the floor: of this one can build the way home. */
    private static void snow(Hand h) {
        if (h.dice.one(2)) return;
        int x = h.x(), z = h.z(), y = h.floor(x, h.dice.between(SEA + 4, 120), z);
        if (y < 0) return;
        double r = h.dice.roll(1.8, 4.6);
        for (int a = -5; a <= 5; a++) for (int c = -5; c <= 5; c++) {
            double d = Math.hypot(a, c) + h.dice.roll(0, 0.7);
            if (d > r) continue;
            int f = h.floor(x + a, y + 3, z + c);
            if (f < 0 || Math.abs(f - y) > 2) continue;
            h.lay(x + a, f, z + c, Blocks.SNOW_BLOCK.defaultBlockState());
            if (d < r * 0.5 && h.get(x + a, f + 1, z + c).isAir()) h.lay(x + a, f + 1, z + c, d < r * 0.25 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.SNOW.defaultBlockState());
        }
    }

    private static void fire(Hand h) {
        for (int i = 0; i < 3; i++) {
            int x = h.x(), z = h.z(), y = h.floor(x, h.dice.between(SEA + 4, 130), z);
            if (y < 0) continue;
            for (int k = 0; k < 9; k++) {
                int a = x + h.dice.between(-3, 3), c = z + h.dice.between(-3, 3), f = h.floor(a, y + 3, c);
                if (f > 0 && h.get(a, f, c).is(dragonaether.block.WhiteFireBlock.FEEDS)) h.put(a, f + 1, c, "white_fire");
            }
        }
    }

    // ---- the groves

    private static void trees(Hand h, boolean dawn) {
        ResourceKey<Biome> grove = dawn ? DAWN : DUSK;
        Block floor = (dawn ? Groves.DAWN : Groves.DUSK).floor.get();
        // each hall for itself, from above
        for (int from = 146; from > SEA + 4; from -= 26) for (int i = 0, n = dawn ? 2 : 3; i < n; i++) {
            int x = h.x(), z = h.z(), y = h.floor(x, from, z);
            if (y < 0 || y < from - 26 || !h.get(x, y, z).is(floor) || !h.in(grove, x, y, z)) continue;
            int room = h.room(x, y + 1, z, 46), high = Math.min(room - 6, i == 0 ? h.dice.between(dawn ? 13 : 17, dawn ? 26 : 32) : h.dice.between(8, 15));
            if (high < 8) continue;
            if (dawn) Trees.dawn(h, h.dice, x, y, z, high);
            else Trees.dusk(h, h.dice, x, y, z, high);
        }
    }

    private static void plants(Hand h, boolean dawn) {
        Groves.Wood wood = dawn ? Groves.DAWN : Groves.DUSK;
        for (int patch = 0; patch < 11; patch++) {
            int x = h.x(), z = h.z(), y = h.floor(x, h.dice.between(SEA + 4, 140), z);
            if (y < 0 || !h.get(x, y, z).is(wood.floor.get())) continue;
            for (int k = 0; k < 26; k++) {
                int a = x + h.dice.between(-4, 4), c = z + h.dice.between(-4, 4), f = h.floor(a, y + 4, c);
                if (f < 0 || !h.get(a, f, c).is(wood.floor.get()) || !h.get(a, f + 1, c).isAir()) continue;
                int n = h.dice.below(100);
                if (dawn) h.set(a, f + 1, c, n < 8 ? "dawn_sprout" : n == 8 ? "dusk_sprout" : "dawn_grass");
                else if (n < 5 && h.room(a, f + 1, c, 12) > 6) climb(h, a, f + 1, c, h.dice.between(3, 11));
                else h.set(a, f + 1, c, n < 13 ? "dusk_sprout" : n < 46 ? "dusk_blades" : "dusk_grass");
            }
        }
        if (!dawn) return;
        // threads from the vault
        for (int i = 0; i < 14; i++) {
            int x = h.x(), z = h.z(), y = h.vault(x, h.dice.between(SEA + 8, 130), z);
            if (y < 0 || !h.in(DAWN, x, y, z)) continue;
            for (int k = 0; k < 5; k++) {
                int a = x + h.dice.between(-2, 2), c = z + h.dice.between(-2, 2), v = h.vault(a, y - 6, c), n = 0, long_ = h.dice.between(2, 17);
                if (v < 0) continue;
                while (n < long_ && h.get(a, v - 1 - n, c).isAir()) n++;
                for (int q = 0; q < n; q++) h.set(a, v - 1 - q, c, q == n - 1 ? "dawn_fringe" : "dawn_fringe_plant");
            }
        }
    }

    private static void climb(Hand h, int x, int y, int z, int length) {
        for (int k = 0; k < length && h.get(x, y + k, z).isAir(); k++) h.set(x, y + k, z, k == length - 1 || !h.get(x, y + k + 1, z).isAir() ? "dusk_spiral" : "dusk_spiral_plant");
    }

    // ---- the valley: what is left of birds as big as houses

    private static void wings(Hand h) {
        if (h.dice.one(34)) traces(h);
        if (!h.dice.one(5)) return;
        int x = h.x0 + 8, z = h.z0 + 8, y = h.floor(x, h.dice.between(60, 130), z);
        if (y < 0 || !h.in(VALLEY, x, y, z) || h.room(x, y + 1, z, 30) < 14) return;
        // two wings that stand open, each a bow of bone with long feathers on it
        double turn = h.dice.roll(0, 6.28), fx = Math.cos(turn), fz = Math.sin(turn), high = h.dice.roll(8, Math.min(15, h.room(x, y + 1, z, 30) - 4));
        for (int side = -1; side <= 1; side += 2) {
            if (h.dice.one(5)) continue;
            double px = x + 0.5 + fx * side * 1.5, py = y, pz = z + 0.5 + fz * side * 1.5;
            for (int k = 1; k <= 9; k++) {
                double t = k / 9.0, out = 1.5 + Math.sin(t * 2.0) * high * 0.85, up = high * Math.sin(t * 2.5) * (t < 0.62 ? 1 : 1.0 - (t - 0.62) * 0.5), nx = x + 0.5 + fx * side * out, nz = z + 0.5 + fz * side * out, ny = y + up;
                h.beam(px, py, pz, nx, ny, nz, 1.1 - t * 0.6, 1.05 - t * 0.65, "minecraft:bone_block");
                if (k > 2 && !h.dice.one(6)) h.beam(nx, ny, nz, nx + fx * side * 1.2 - fz * 1.5, Math.max(y + 0.5, ny - high * (0.75 - 0.3 * t)), nz + fz * side * 1.2 + fx * 1.5, 0.45, 0.1, "minecraft:bone_block");
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        h.beam(x + 0.5 - fz * 4, y + 0.5, z + 0.5 + fx * 4, x + 0.5 + fz * 4, y + 1.5, z + 0.5 - fx * 4, 1.2, 0.8, "minecraft:bone_block");
    }

    /** Somebody very big was here: a boulder with three furrows through it, as from claws, and a piece of the chain that did not hold him. */
    private static void traces(Hand h) {
        int x = h.x0 + 8, z = h.z0 + 8, y = h.floor(x, h.dice.between(50, 130), z);
        if (y < 0 || !h.in(VALLEY, x, y, z)) return;
        boolean along = h.dice.one(2);
        double r = h.dice.roll(2.4, 3.6);
        int w = (int) Math.ceil(r);
        for (int a = -w; a <= w; a++) for (int c = -w; c <= w; c++) for (int b = -1; b <= w; b++) {
            if (Math.sqrt(a * a + c * c + b * b * 1.3) > r) continue;
            boolean claw = b >= 0 && Math.floorMod(along ? a : c, 2) == 0 && Math.abs(along ? a : c) <= 2 && (along ? c : a) > b - 1;
            if (!claw) h.set(x + a, y + 1 + b, z + c, "whitestone");
        }
        int n = h.dice.between(4, 9), way = h.dice.of(-1, 1);
        for (int k = 0; k < n; k++) {
            int cx = along ? x + way * (w + 1 + k) : x, cz = along ? z : z + way * (w + 1 + k), f = h.floor(cx, y + 3, cz);
            if (f < 0 || k == n - 2) continue;
            h.put(cx, f + 1, cz, "minecraft:iron_chain[axis=" + (along ? "x" : "z") + "]");
        }
    }

    // ---- the deltas: towers of ice that nearly meet

    private static void spires(Hand h) {
        for (int i = 0; i < 2; i++) {
            int x = h.x(), z = h.z(), y = h.floor(x, h.dice.between(50, 140), z);
            if (y < 0 || !h.in(DELTAS, x, y, z)) continue;
            double big = h.dice.one(4) ? h.dice.roll(12, 24) : h.dice.roll(5, 12);
            for (int k = 0, n = h.dice.between(3, 6); k < n; k++) spear(h, x + (k == 0 ? 0 : h.dice.between(-4, 4)), y - 1, z + (k == 0 ? 0 : h.dice.between(-4, 4)), 1, big * (k == 0 ? 1 : h.dice.roll(0.25, 0.65)), Math.min(2.6, 0.7 + big * 0.09) * (k == 0 ? 1 : 0.7));
        }
    }
}
