package dragondeep.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondeep.Content;
import dragondeep.DragonDeep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import dragondeep.block.VineBlock;

import java.util.Locale;

/** All that grows, lies about and hangs in the Echo, one chunk at a time: each {@link Kind} looks for its own land in it. */
public record EchoFeature(Kind kind) implements Feature {
    public enum Kind implements StringRepresentable {
        ROCK, VAULT, LAMP_GARDENS, TITAN_OSSUARY, SILENT_SEA, HANGING_QUARTER, CRYSTAL_DESERT, LAMP_GARDENS_PLANTS, TITAN_OSSUARY_PLANTS, SILENT_SEA_PLANTS, HANGING_QUARTER_PLANTS, CRYSTAL_DESERT_PLANTS;

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public static final ResourceKey<Biome> GARDENS = biome("lamp_gardens"), OSSUARY = biome("titan_ossuary"), SEA = biome("silent_sea"), QUARTER = biome("hanging_quarter"), DESERT = biome("crystal_desert");
    private static final MapCodec<EchoFeature> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Kind.CODEC.fieldOf("kind").forGetter(EchoFeature::kind)).apply(i, EchoFeature::new));
    /** a height that is open air nearly everywhere: from here one looks for the floor and for the vault */
    private static final int AIR = 128;

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, DragonDeep.id(name));
    }

    public static void register(IEventBus bus) {
        DeferredRegister<MapCodec<? extends Feature>> types = DeferredRegister.create(Registries.FEATURE_TYPE, DragonDeep.ID);
        types.register("echo", () -> CODEC);
        types.register(bus);
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource dice, BlockPos origin) {
        Hand hand = new Hand(level, dice, origin.getX(), origin.getZ());
        switch (this.kind) {
            case ROCK -> rock(hand);
            case VAULT -> vault(hand);
            case LAMP_GARDENS -> gardens(hand);
            case TITAN_OSSUARY -> ossuary(hand);
            case SILENT_SEA -> sea(hand);
            case HANGING_QUARTER -> quarter(hand);
            case CRYSTAL_DESERT -> desert(hand);
            default -> plants(hand, this.kind);
        }
        return true;
    }

    // ---- tools

    /** What it takes to put things into a chunk and those around it. */
    private static final class Hand {
        final WorldGenLevel level;
        final RandomSource dice;
        final int x0, z0;
        private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        /** the nine chunks that may be looked at: asking them is much faster than asking the world */
        private final ChunkAccess[] around = new ChunkAccess[9];

        Hand(WorldGenLevel level, RandomSource dice, int x0, int z0) {
            this.level = level;
            this.dice = dice;
            this.x0 = x0;
            this.z0 = z0;
        }

        int x() {
            return this.x0 + this.dice.nextInt(16);
        }

        int z() {
            return this.z0 + this.dice.nextInt(16);
        }

        boolean one(int in) {
            return this.dice.nextInt(in) == 0;
        }

        double between(double a, double b) {
            return a + this.dice.nextDouble() * (b - a);
        }

        private ChunkAccess chunk(int x, int z) {
            int i = (x >> 4) - (this.x0 >> 4) + 1, j = (z >> 4) - (this.z0 >> 4) + 1;
            if (i < 0 || j < 0 || i > 2 || j > 2) return this.level.getChunk(x >> 4, z >> 4);
            ChunkAccess c = this.around[i * 3 + j];
            return c != null ? c : (this.around[i * 3 + j] = this.level.getChunk(x >> 4, z >> 4));
        }

        BlockState get(int x, int y, int z) {
            return this.chunk(x, z).getBlockState(this.p.set(x, y, z));
        }

        boolean open(int x, int y, int z) {
            BlockState s = this.get(x, y, z);
            return s.isAir() || s.is(Blocks.WATER);
        }

        boolean near(int x, int z) {
            return x >= this.x0 - 16 && x < this.x0 + 32 && z >= this.z0 - 16 && z < this.z0 + 32;
        }

        void set(int x, int y, int z, BlockState state) {
            if (y > 5 && y < 250 && this.near(x, z)) this.level.setBlock(this.p.set(x, y, z), state, Block.UPDATE_CLIENTS);
        }

        /** only where there is nothing yet */
        void put(int x, int y, int z, BlockState state) {
            if (y > 5 && y < 250 && this.near(x, z) && this.open(x, y, z)) this.level.setBlock(this.p.set(x, y, z), state, Block.UPDATE_CLIENTS);
        }

        /** the height of the first firm block below the open air, also under water, or -1 */
        int floor(int x, int z) {
            ChunkAccess chunk = this.chunk(x, z);
            if (!chunk.getBlockState(this.p.set(x, AIR, z)).isAir()) return -1;
            for (int y = AIR - 1; y > 6; y--) {
                // whole sections of nothing
                if ((y & 15) == 15 && chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) y -= 15;
                else {
                    BlockState s = chunk.getBlockState(this.p.set(x, y, z));
                    if (!s.isAir() && !s.is(Blocks.WATER)) return y;
                }
            }
            return -1;
        }

        /** the lowest block of the vault, or -1 */
        int roof(int x, int z) {
            ChunkAccess chunk = this.chunk(x, z);
            if (!chunk.getBlockState(this.p.set(x, AIR, z)).isAir()) return -1;
            for (int y = AIR; y < 250; y++) {
                if ((y & 15) == 0 && chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) y += 15;
                else if (!chunk.getBlockState(this.p.set(x, y, z)).isAir()) return y;
            }
            return -1;
        }

        /** Whether nobody has built here: what grows must not stand in the middle of a hall. */
        boolean wild(int x, int z, int wide) {
            var cradle = this.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getValue(dragondeep.DragonDeep.id("cradle"));
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                int a = x + i * wide, c = z + j * wide;
                if (!this.near(a, c)) continue;
                // under the ribs of a cradle one does not see what the floor is
                if (cradle != null && !this.chunk(a, c).getReferencesForStructure(cradle).isEmpty()) return false;
                int y = this.floor(a, c);
                if (y < 0) continue;
                BlockState s = this.get(a, y, c);
                if (s.is(Content.ECHO_TILES.get()) || s.is(Content.ECHO_BRICKS.get()) || s.is(Content.POLISHED_ECHO_STONE.get()) || s.is(Content.FELT.get()) || s.is(Content.CHISELED_ECHO.get()) || s.is(Content.ORGAN_CORE.get()) || s.is(Blocks.SCULK_CATALYST) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.POLISHED_BLACKSTONE) || s.is(Blocks.GILDED_BLACKSTONE)) return false;
            }
            return true;
        }

        boolean in(ResourceKey<Biome> biome, int x, int y, int z) {
            return this.level.getBiome(this.p.set(x, y, z)).is(biome);
        }

        void ball(double cx, double cy, double cz, double rx, double ry, BlockState state, double ragged) {
            for (int x = Mth.floor(cx - rx); x <= cx + rx; x++) for (int y = Mth.floor(cy - ry); y <= cy + ry; y++) for (int z = Mth.floor(cz - rx); z <= cz + rx; z++) {
                double d = sq((x - cx) / rx) + sq((y - cy) / ry) + sq((z - cz) / rx);
                if (d < 1 - ragged * this.dice.nextDouble()) this.put(x, y, z, state);
            }
        }

        /** a round beam from one point to another; the blocks lie along it */
        void beam(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, BlockState state) {
            double len = Math.sqrt(sq(x1 - x0) + sq(y1 - y0) + sq(z1 - z0));
            int n = Math.max(1, (int) Math.ceil(len * 1.4));
            BlockState s = state;
            if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                double ax = Math.abs(x1 - x0), ay = Math.abs(y1 - y0), az = Math.abs(z1 - z0);
                s = state.setValue(RotatedPillarBlock.AXIS, ay >= ax && ay >= az ? Direction.Axis.Y : ax >= az ? Direction.Axis.X : Direction.Axis.Z);
            }
            for (int i = 0; i <= n; i++) {
                double t = i / (double) n, x = Mth.lerp(t, x0, x1), y = Mth.lerp(t, y0, y1), z = Mth.lerp(t, z0, z1), r = Mth.lerp(t, r0, r1);
                int w = Mth.ceil(r);
                for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) for (int c = -w; c <= w; c++) if (a * a + b * b + c * c <= r * r + 0.3) this.put(Mth.floor(x + a), Mth.floor(y + b), Mth.floor(z + c), s);
            }
        }

        /** hangs from below a point as far as there is air */
        void vine(int x, int y, int z, int most) {
            int n = 0;
            while (n < most && this.near(x, z) && this.get(x, y - n, z).isAir()) n++;
            for (int i = 0; i < n; i++) this.set(x, y - i, z, Content.LIGHT_VINE.get().defaultBlockState().setValue(VineBlock.TIP, i == n - 1).setValue(VineBlock.LIT, false));
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    private static BlockState of(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> block) {
        return block.get().defaultBlockState();
    }

    /** A light that went out long ago, and does not come back by itself. */
    private static BlockState dead(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> block) {
        return of(block).setValue(dragondeep.block.Shy.LIT, false).setValue(dragondeep.block.Shy.STEADY, true);
    }

    // ---- in the stone

    private static void rock(Hand h) {
        BlockState vein = of(Content.VEIN), stone = of(Content.ECHO_STONE);
        // in the ground, on its skin and on that of the vault
        for (int i = 0; i < 9; i++) {
            int x = h.x(), z = h.z(), y = i < 5 ? 8 + h.dice.nextInt(52) : i < 7 ? h.floor(x, z) - 1 : h.roof(x, z) + 1;
            if (y < 7) continue;
            for (int n = 0, most = 2 + h.dice.nextInt(5); n < most; n++) {
                int a = x + h.dice.nextInt(3) - 1, b = y + h.dice.nextInt(3) - 1, c = z + h.dice.nextInt(3) - 1;
                if (h.get(a, b, c) == stone) h.set(a, b, c, vein);
            }
        }
        // rooms in the deep where crystals have grown for ever
        if (h.one(26)) {
            int x = h.x0 + 8, z = h.z0 + 8, y = 16 + h.dice.nextInt(22);
            double r = h.between(5, 8);
            BlockState crystal = of(Content.CRYSTAL), lamp = of(Content.CRYSTAL_LAMP), air = Blocks.CAVE_AIR.defaultBlockState();
            for (int a = -9; a <= 9; a++) for (int b = -9; b <= 9; b++) for (int c = -9; c <= 9; c++) {
                double d = Math.sqrt(a * a + b * b * 1.5 + c * c);
                if (d < r) h.set(x + a, y + b, z + c, air);
                else if (d < r + 1.3 && h.get(x + a, y + b, z + c).isSolidRender()) h.set(x + a, y + b, z + c, h.one(14) ? lamp : h.one(3) ? vein : crystal);
            }
            for (int i = 0; i < 26; i++) cluster(h, x + h.dice.nextInt(15) - 7, y + h.dice.nextInt(13) - 6, z + h.dice.nextInt(15) - 7);
        }
    }

    /** A crystal on whatever is next to it. */
    private static void cluster(Hand h, int x, int y, int z) {
        if (!h.near(x, z) || !h.get(x, y, z).isAir()) return;
        for (Direction d : Direction.values()) if (h.get(x - d.getStepX(), y - d.getStepY(), z - d.getStepZ()).isSolidRender() || h.get(x - d.getStepX(), y - d.getStepY(), z - d.getStepZ()).is(Content.CRYSTAL.get())) {
            h.set(x, y, z, of(Content.CRYSTAL_CLUSTER).setValue(AmethystClusterBlock.FACING, d));
            return;
        }
    }

    // ---- above: roots and slow stars

    private static void vault(Hand h) {
        // now and then a small cold light, often two and two, as if something looked down
        if (h.one(7)) {
            int x = h.x(), z = h.z(), y = h.roof(x, z);
            if (y > 0) {
                h.set(x, y, z, of(Content.STAR));
                int two = h.roof(x + 2, z);
                if (!h.one(4) && Math.abs(two - y) < 2) h.set(x + 2, two, z, of(Content.STAR));
            }
        }
        int x = h.x(), z = h.z(), y = h.roof(x, z);
        if (y < 0) return;
        boolean garden = h.in(GARDENS, x, y, z), sea = h.in(SEA, x, y, z), desert = h.in(DESERT, x, y, z);
        if (!desert) for (int i = 0, n = garden ? 9 : sea ? 5 : 2; i < n; i++) {
            int a = h.x(), c = h.z(), b = h.roof(a, c);
            if (b > 0) h.vine(a, b - 1, c, 4 + h.dice.nextInt(garden ? 26 : 16));
        }
        if (h.one(garden ? 2 : sea ? 4 : desert ? 40 : 7)) root(h, x, y, z, garden ? h.between(26, 60) : h.between(14, 40));
    }

    /** A root as thick as a tree that has come through the vault, forks, and shines. */
    private static void root(Hand h, int x, int y, int z, double length) {
        BlockState wood = of(Content.SKY_ROOT);
        double turn = h.between(0, Math.PI * 2);
        for (int arm = 0, arms = 2 + h.dice.nextInt(3); arm < arms; arm++) {
            double px = x + 0.5, py = y + 2, pz = z + 0.5, a = turn + arm * Math.PI * 2 / arms + h.between(-0.5, 0.5), left = length * h.between(0.45, 1), thick = arm == 0 ? 1.7 : 1.1, lean = h.between(0.3, 0.9);
            for (int part = 0; part < 6 && left > 0 && py > 90; part++) {
                double step = Math.min(left, h.between(5, 10)), nx = px + Math.cos(a) * step * lean, nz = pz + Math.sin(a) * step * lean, ny = py - step * h.between(0.6, 1);
                if (Math.abs(nx - h.x0 - 8) > 21 || Math.abs(nz - h.z0 - 8) > 21) break;
                double next = Math.max(0, thick - 0.34);
                h.beam(px, py, pz, nx, ny, nz, thick, next, wood);
                if (h.one(2)) h.vine(Mth.floor(nx), Mth.floor(ny) - 1, Mth.floor(nz), 3 + h.dice.nextInt(14));
                px = nx;
                py = ny;
                pz = nz;
                thick = next;
                left -= step;
                a += h.between(-0.7, 0.7);
                lean *= 0.75;
            }
        }
    }

    // ---- the gardens: caps as tall as towers, black ones and pale ones

    private static void gardens(Hand h) {
        int n = h.one(3) ? 2 : 1;
        for (int i = 0; i < n; i++) {
            int x = h.x(), z = h.z(), y = h.floor(x, z);
            if (y < 57 || !h.in(GARDENS, x, y, z) || !h.wild(x, z, 7)) continue;
            lamp(h, x, y, z, i == 0 ? h.between(14, 38) : h.between(7, 14));
        }
        if (h.one(6)) {
            int x = h.x0 + 8, z = h.z0 + 8, y = h.floor(x, z);
            if (y > 57 && h.in(GARDENS, x, y, z) && h.wild(x, z, 8)) fingers(h, x, y, z, h.between(5, 12));
        }
    }

    /** What grows out of the ground there looks like a hand. It is only a fungus. */
    private static void fingers(Hand h, int x, int y, int z, double size) {
        BlockState skin = of(Content.LAMP_STEM), nail = of(Content.ROSE_CAP);
        double a = h.between(0, 6.28), ax = Math.cos(a), az = Math.sin(a);
        for (int i = 0; i < 5; i++) {
            double side = (i - 1.6) * size * 0.24, len = size * new double[]{0.78, 1, 1.1, 0.98, 0.6}[i], r = Math.max(0.5, size * (i == 4 ? 0.12 : 0.1)), out = i == 4 ? size * 0.34 : 0, px = x + ax * (side + out), pz = z + az * (side + out), py = y - 1;
            // three parts, each one more bent than the one before
            double bend = h.between(0.05, 0.22);
            for (int part = 0; part < 3; part++) {
                double step = len * (part == 0 ? 0.46 : part == 1 ? 0.33 : 0.24), lean = Math.sin(bend) * step, nx = px - az * lean + ax * side * 0.09, nz = pz + ax * lean + az * side * 0.09, ny = py + Math.cos(bend) * step;
                h.beam(px, py, pz, nx, ny, nz, r * (1.1 - part * 0.16), r * (0.94 - part * 0.16), skin);
                if (part == 2) h.set(Mth.floor(nx), Mth.floor(ny), Mth.floor(nz), nail);
                px = nx;
                py = ny;
                pz = nz;
                bend += h.between(0.3, 0.62);
            }
        }
    }

    static void lamp(Hand h, int x, int y, int z, double height) {
        BlockState stem = of(Content.LAMP_STEM), cap = of(h.one(3) ? Content.ROSE_CAP : h.one(8) ? Content.AMBER_CAP : Content.TEAL_CAP), light = dead(Content.STAR);
        double r = height > 26 ? 2.1 : height > 17 ? 1.5 : height > 11 ? 1 : 0.3, a = h.between(0, Math.PI * 2), lean = h.between(0, height * 0.16), tx = x + 0.5 + Math.cos(a) * lean, tz = z + 0.5 + Math.sin(a) * lean, wide = Math.min(13, height * h.between(0.3, 0.42) + 1.5);
        // a foot that spreads, and a stem that bends a little
        if (r > 0.9) for (int i = 0; i < 5; i++) {
            double b = a + i * 1.256;
            h.beam(x + 0.5, y + 1.6, z + 0.5, x + 0.5 + Math.cos(b) * (r + 2), y - 1, z + 0.5 + Math.sin(b) * (r + 2), r * 0.6, 0.5, stem);
        }
        double mx = x + 0.5 + Math.cos(a) * lean * 0.2, mz = z + 0.5 + Math.sin(a) * lean * 0.2, my = y + height * 0.5;
        h.beam(x + 0.5, y - 1, z + 0.5, mx, my, mz, r, r * 0.8, stem);
        h.beam(mx, my, mz, tx, y + height, tz, r * 0.8, r * 0.6, stem);
        double top = y + height, deep = wide * h.between(0.42, 0.62);
        boolean bell = !h.one(3);
        int lights = 0;
        for (int dx = -Mth.ceil(wide); dx <= wide; dx++) for (int dz = -Mth.ceil(wide); dz <= wide; dz++) {
            double d = Math.sqrt(dx * dx + dz * dz) / wide;
            if (d > 1) continue;
            // a dome with a skin of one or two blocks, hollow below; its rim hangs down
            double up = Math.sqrt(1 - d * d) * deep, skin = d > 0.8 ? 2.2 : 1.6, torn = Math.sin(Math.atan2(dz, dx) * 5 + a) * 0.5 + Math.sin(Math.atan2(dz, dx) * 11 + a * 3) * 0.5, drop = bell ? d * d * d * deep * (0.9 + torn * 0.5) : d > 0.86 ? 1.4 + torn : 0;
            int px = Mth.floor(tx + dx), pz = Mth.floor(tz + dz);
            for (int q = Mth.floor(up - skin - drop); q <= up - (bell ? drop : 0); q++) h.put(px, Mth.floor(top) + q, pz, cap);
            int under = Mth.floor(top + up - skin - drop) - 1;
            if (d < 0.55 && lights < (wide > 6 ? 3 : 1) && h.one(9)) {
                h.put(px, under, pz, light);
                lights++;
            } else if (d > 0.3 && h.one(wide > 6 ? 9 : 14)) h.vine(px, under, pz, 2 + h.dice.nextInt(Math.max(3, (int) (height * 0.4))));
        }
    }

    // ---- the ossuary: what is left of those who were here before everything

    private static void ossuary(Hand h) {
        BlockState bone = of(Content.TITAN_BONE);
        int x = h.x(), z = h.z(), y = h.floor(x, z);
        if (y > 57 && h.in(OSSUARY, x, y, z) && h.one(2) && h.wild(x, z, 7)) {
            // a single bone that stands in the dust, or lies there
            double a = h.between(0, 6.28), len = h.between(5, 15), up = h.one(3) ? 0.1 : h.between(0.5, 1), r = h.between(0.8, 1.7);
            double ex = x + Math.cos(a) * len * (1.1 - up), ez = z + Math.sin(a) * len * (1.1 - up), ey = y + len * up;
            h.beam(x + 0.5, y - 2, z + 0.5, ex, ey, ez, r, r * 0.55, bone);
            if (up < 0.3) {
                h.ball(x + 0.5, y + 0.6, z + 0.5, r + 1.1, r + 0.7, bone, 0.1);
                h.ball(ex, ey, ez, r + 0.8, r + 0.6, bone, 0.1);
            }
        }
        if (h.one(8)) {
            int sx = h.x0 + 8, sz = h.z0 + 8, sy = h.floor(sx, sz);
            if (sy > 57 && h.in(OSSUARY, sx, sy, sz) && h.wild(sx, sz, 8)) skull(h, sx, sy, sz, h.between(3.2, 5.6));
        }
        if (!h.one(7)) return;
        // a chest as big as a church: a back, and ribs on both sides
        x = h.x0 + 8;
        z = h.z0 + 8;
        y = h.floor(x, z);
        if (y < 58 || !h.in(OSSUARY, x, y, z) || !h.wild(x, z, 9) || !h.wild(x, z, 16)) return;
        double a = h.between(0, 6.28), fx = Math.cos(a), fz = Math.sin(a), high = h.between(11, 20), wide = high * h.between(0.62, 0.8), tilt = h.between(-0.25, 0.25);
        int pairs = 4 + h.dice.nextInt(3);
        double gap = Math.min(5.2, 30.0 / pairs);
        for (int i = 0; i < pairs; i++) {
            double s = (i - (pairs - 1) / 2.0) * gap, size = 1 - 0.09 * Math.abs(i - pairs * 0.4), cx = x + fx * s, cz = z + fz * s, back = y + high * size * 0.92 + s * tilt;
            h.ball(cx, back, cz, 1.9, 1.6, bone, 0);
            if (i > 0) h.beam(cx - fx * gap, back - tilt * gap, cz - fz * gap, cx, back, cz, 1.2, 1.2, bone);
            for (int side : new int[]{-1, 1}) {
                double broken = h.one(4) ? h.between(0.35, 0.7) : 1, px = cx, py = back, pz = cz;
                for (int q = 1; q <= 9 * broken; q++) {
                    double t = q / 9.0 * 2.5, out = Math.sin(t) * wide * size * 1.08, down = (1 - Math.cos(t)) * high * size * 0.56, nx = cx - fz * side * out, nz = cz + fx * side * out, ny = back - down;
                    h.beam(px, py, pz, nx, ny, nz, 1 - q * 0.05, 0.95 - q * 0.05, bone);
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
        }
    }

    /** It has sunk into the dust, and it looks at the way. */
    private static void skull(Hand h, int x, int y, int z, double r) {
        BlockState bone = of(Content.TITAN_BONE), dust = of(Content.TITAN_DUST);
        double a = h.between(0, 6.28), fx = Math.cos(a), fz = Math.sin(a), cy = y + r * 0.55;
        int w = Mth.ceil(r * 1.3);
        for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) for (int k = -w; k <= w; k++) {
            // along the way it looks, to its side, up
            double ahead = i * fx + j * fz, side = -i * fz + j * fx, up = k;
            double brain = sq(ahead / (r * 1.12)) + sq(side / r) + sq(up / (r * 0.98)), jaw = Math.max(Math.abs(ahead - r * 0.62) / (r * 0.56), Math.max(Math.abs(side) / (r * 0.6), Math.abs(up + r * 0.72) / (r * 0.5)));
            if (brain > 1 && jaw > 1) continue;
            boolean eye = ahead > r * 0.5 && sq((Math.abs(side) - r * 0.44) / (r * 0.28)) + sq((up + r * 0.02) / (r * 0.27)) < 1, nose = ahead > r * 0.8 && Math.abs(side) < r * 0.13 && Math.abs(up + r * 0.42) < r * 0.16, teeth = ahead > r * 1.02 && Math.abs(up + r * 0.86) < 0.6 && Math.floorMod((int) Math.round(side), 2) == 0;
            if (eye || nose || teeth) continue;
            h.put(x + i, Mth.floor(cy + k), z + j, bone);
        }
        for (int i = 0; i < 24; i++) {
            int bx = x + h.dice.nextInt(2 * w + 1) - w, bz = z + h.dice.nextInt(2 * w + 1) - w;
            h.put(bx, y + 1, bz, dust);
        }
    }

    // ---- the sea that makes no sound

    private static void sea(Hand h) {
        // something pale on the bottom, and seldom a light
        for (int i = 0; i < 3; i++) {
            int x = h.x(), z = h.z(), y = h.floor(x, z);
            if (y > 54 || y < 10 || !h.in(SEA, x, y, z)) continue;
            if (h.one(3)) h.ball(x, y + 0.5, z, h.between(1, 2.4), h.between(0.8, 1.6), of(h.one(3) ? Content.ROSE_CAP : Content.TEAL_CAP), 0.5);
            else if (h.one(2)) h.put(x, y + 1, z, dead(Content.STAR));
        }
        if (h.one(26)) {
            // a bell that fell in, and that nobody has heard since
            int bx = h.x0 + 8, bz = h.z0 + 8, by = h.floor(bx, bz);
            if (by < 50 && by > 12 && h.in(SEA, bx, by, bz)) for (int k = 0; k < 9; k++) {
                double r = k < 2 ? 4.6 - k * 0.5 : k < 7 ? 3.7 - k * 0.12 : 2.6 - (k - 7) * 1.2;
                for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) {
                    double d = Math.sqrt(i * i + j * j), lean = k * 0.32;
                    if (d <= r && (d > r - 1.2 || k == 8)) h.put(bx + i + Mth.floor(lean), by - 1 + k, bz + j, (h.one(5) ? Blocks.GILDED_BLACKSTONE : h.one(3) ? Blocks.BLACKSTONE : Blocks.POLISHED_BLACKSTONE).defaultBlockState());
                }
            }
        }
        int x = h.x(), z = h.z(), y = h.floor(x, z);
        if (y < 57 || !h.in(SEA, x, y, z) || !h.one(2)) return;
        willow(h, x, y, z, h.between(8, 17));
    }

    /** A tree that weeps light over the water. */
    static void willow(Hand h, int x, int y, int z, double height) {
        BlockState wood = of(Content.SKY_ROOT), leaf = of(Content.HUSH_LEAVES);
        double a = h.between(0, 6.28), tx = x + 0.5 + Math.cos(a) * height * 0.22, tz = z + 0.5 + Math.sin(a) * height * 0.22, ty = y + height * 0.68;
        h.beam(x + 0.5, y - 1, z + 0.5, tx, ty, tz, height > 12 ? 1.5 : 1, 0.7, wood);
        for (int i = 0, n = 5 + h.dice.nextInt(3); i < n; i++) {
            double b = i * 6.28 / n + h.between(-0.3, 0.3), out = height * h.between(0.36, 0.56), ex = tx + Math.cos(b) * out, ez = tz + Math.sin(b) * out, ey = ty + height * h.between(0.12, 0.3);
            h.beam(tx, ty, tz, ex, ey, ez, 0.6, 0.2, wood);
            h.ball(ex, ey + 0.4, ez, h.between(2, 3.2), 1.7, leaf, 0.35);
            for (int q = 0; q < 9; q++) {
                int vx = Mth.floor(ex + h.between(-2.8, 2.8)), vz = Mth.floor(ez + h.between(-2.8, 2.8)), vy = Mth.floor(ey) - 1, len = 3 + h.dice.nextInt((int) (height * 0.55));
                if (!h.near(vx, vz)) continue;
                if (h.get(vx, vy + 1, vz).isAir()) continue;
                if (h.one(4)) h.vine(vx, vy, vz, len + 1);
                else for (int k = 0; k < len && h.get(vx, vy - k, vz).isAir() && vy - k > y + 1; k++) h.set(vx, vy - k, vz, leaf);
            }
        }
        h.ball(tx, ty + height * 0.3, tz, 3, 2, leaf, 0.3);
        h.beam(tx, ty, tz, tx, ty + height * 0.28, tz, 0.6, 0.2, wood);
    }

    // ---- below the city that hangs

    private static void quarter(Hand h) {
        BlockState chain = Blocks.IRON_CHAIN.defaultBlockState(), bricks = of(Content.ECHO_BRICKS), wall = of(Content.ECHO_WALL), lantern = of(Content.PALE_LANTERN).setValue(LanternBlock.HANGING, true);
        windows(h);
        for (int i = 0; i < 7; i++) {
            int x = h.x(), z = h.z(), y = h.roof(x, z);
            if (y < 0 || !h.in(QUARTER, x, y, z)) continue;
            int len = 5 + h.dice.nextInt(34);
            int k = 0;
            for (; k < len && h.get(x, y - 1 - k, z).isAir(); k++) h.set(x, y - 1 - k, z, chain);
            if (k > 0 && h.get(x, y - 1 - k, z).isAir()) h.set(x, y - 1 - k, z, h.one(9) ? lantern : lantern.setValue(dragondeep.block.Shy.LIT, false).setValue(dragondeep.block.Shy.STEADY, true));
        }
        // pillars that have fallen down with what they carried
        int x = h.x(), z = h.z(), y = h.floor(x, z);
        if (y < 40 || !h.in(QUARTER, x, y, z) || !h.one(3)) return;
        int high = 3 + h.dice.nextInt(9);
        for (int i = -1; i <= high; i++) h.put(x, y + i, z, i == high && h.one(2) ? wall : of(Content.ECHO_PILLAR));
        for (int i = 0; i < 14; i++) {
            int a = x + h.dice.nextInt(9) - 4, c = z + h.dice.nextInt(9) - 4, b = h.floor(a, c);
            if (b > 30 && h.near(a, c)) h.put(a, b + 1, c, h.one(3) ? of(Content.ECHO_SLAB) : h.one(2) ? bricks : of(Content.ECHO_TILES));
        }
    }

    /** Somebody has carved rooms into the teeth of the vault, floor over floor. Nearly all of them are dark. */
    private static void windows(Hand h) {
        BlockState glass = dead(Content.EMBER_STAR);
        for (int i = 0; i < 9; i++) {
            int x = h.x(), z = h.z(), y = 108 + h.dice.nextInt(92);
            if (!h.get(x, y, z).isAir()) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(h.dice), side = d.getClockWise();
            int floors = 1 + h.dice.nextInt(4), wide = 1 + h.dice.nextInt(3), lit = h.one(6) ? 1 + h.dice.nextInt(2) : 0;
            for (int f = 0; f < floors; f++) for (int w = 0; w < wide; w++) window(h, x + side.getStepX() * w * 3, y + f * 5, z + side.getStepZ() * w * 3, d, h.dice.nextInt(4) < lit ? of(Content.EMBER_STAR).setValue(dragondeep.block.WindowBlock.WHO, h.one(3)) : glass);
        }
    }

    private static void window(Hand h, int x, int y, int z, Direction d, BlockState glass) {
        for (int k = 0; k < 14; k++) {
            int a = x + d.getStepX() * k, b = z + d.getStepZ() * k;
            if (!h.near(a, b)) return;
            BlockState there = h.get(a, y, b);
            if (there.isAir()) continue;
            if (k == 0 || !there.is(Content.ECHO_STONE.get()) || !h.get(a, y + 1, b).is(Content.ECHO_STONE.get()) || !h.get(a - d.getStepX(), y + 1, b - d.getStepZ()).isAir() || !h.in(QUARTER, a, y, b)) return;
            h.set(a, y, b, glass.setValue(dragondeep.block.WindowBlock.LOW, true));
            h.set(a, y + 1, b, glass);
            if (h.get(a, y - 1, b).isSolidRender()) h.set(a, y - 1, b, of(Content.POLISHED_ECHO_STONE));
            return;
        }
    }

    // ---- the desert that rings

    private static void desert(Hand h) {
        BlockState crystal = of(Content.CRYSTAL), lamp = of(Content.CRYSTAL_LAMP);
        if (h.one(2)) {
            int x = h.x(), z = h.z(), y = h.floor(x, z);
            if (y > 57 && h.in(DESERT, x, y, z) && h.wild(x, z, 7)) {
                double big = h.one(7) ? h.between(22, 40) : h.between(7, 18);
                for (int i = 0, n = 3 + h.dice.nextInt(4); i < n; i++) {
                    double a = i * 6.28 / n + h.between(-0.4, 0.4), len = i == 0 ? big : big * h.between(0.3, 0.65), out = i == 0 ? 0.08 : h.between(0.25, 0.6), r = Math.min(3.6, 0.9 + len * 0.09);
                    spear(h, x + 0.5 + Math.cos(a) * r * (i == 0 ? 0 : 0.8), y - 2, z + 0.5 + Math.sin(a) * r * (i == 0 ? 0 : 0.8), Math.cos(a) * out, 1, Math.sin(a) * out, len, r, crystal, lamp);
                    if (i == 0 && r > 1.9 && !h.one(3)) frozen(h, x, y, z);
                }
            }
        }
        if (h.one(3)) {
            int x = h.x(), z = h.z(), y = h.roof(x, z);
            if (y > 0 && h.in(DESERT, x, y, z)) for (int i = 0; i < 3; i++) {
                double a = h.between(0, 6.28), len = h.between(8, 26);
                spear(h, x + 0.5, y + 2, z + 0.5, Math.cos(a) * 0.25 * i, -1, Math.sin(a) * 0.25 * i, len, 0.8 + len * 0.08, crystal, lamp);
            }
        }
    }

    /** On the side of a crystal, at the height of one's own eyes, somebody stands in it. */
    private static void frozen(Hand h, int x, int y, int z) {
        BlockState who = of(Content.FROZEN);
        for (int side = 0, start = h.dice.nextInt(4), n = 1 + h.dice.nextInt(2); side < n; side++) {
            Direction d = Direction.from2DDataValue(start + side);
            for (int k = 6; k > 0; k--) {
                int a = x + d.getStepX() * k, c = z + d.getStepZ() * k;
                if (!h.get(a, y + 2, c).is(Content.CRYSTAL.get()) || !h.get(a, y + 3, c).is(Content.CRYSTAL.get())) continue;
                h.set(a, y + 3, c, who);
                h.set(a, y + 2, c, who.setValue(dragondeep.block.FrozenBlock.LOW, true));
                break;
            }
        }
    }

    /** Six sides, straight, and a point. */
    private static void spear(Hand h, double x, double y, double z, double dx, double dy, double dz, double len, double r, BlockState crystal, BlockState lamp) {
        for (int k = 0; k <= len; k++) {
            double t = k / len, wide = t < 0.7 ? r * (1 - 0.18 * t) : r * 0.874 * (1 - t) / 0.3, cx = x + dx * k, cz = z + dz * k;
            int w = Mth.ceil(wide), py = Mth.floor(y + dy * k);
            for (int a = -w; a <= w; a++) for (int c = -w; c <= w; c++) {
                double hex = Math.max(Math.abs(a), Math.abs(a) * 0.5 + Math.abs(c) * 0.866);
                if (hex <= wide + 0.1) h.put(Mth.floor(cx + a), py, Mth.floor(cz + c), a == 0 && c == 0 && k == 5 && r > 1.6 ? lamp : crystal);
            }
        }
    }

    // ---- small things

    private static void plants(Hand h, Kind kind) {
        ResourceKey<Biome> land = kind == Kind.LAMP_GARDENS_PLANTS ? GARDENS : kind == Kind.TITAN_OSSUARY_PLANTS ? OSSUARY : kind == Kind.SILENT_SEA_PLANTS ? SEA : kind == Kind.HANGING_QUARTER_PLANTS ? QUARTER : DESERT;
        int n = kind == Kind.LAMP_GARDENS_PLANTS ? 70 : kind == Kind.SILENT_SEA_PLANTS ? 40 : kind == Kind.CRYSTAL_DESERT_PLANTS ? 7 : kind == Kind.TITAN_OSSUARY_PLANTS ? 4 : 6;
        int px = h.x(), pz = h.z();
        for (int i = 0; i < n; i++) {
            // in patches, and some on their own
            if (i % 14 == 0) {
                px = h.x();
                pz = h.z();
            }
            int x = px + h.dice.nextInt(9) - 4, z = pz + h.dice.nextInt(9) - 4, y = h.floor(x, z);
            if (y < 56 || !h.get(x, y + 1, z).isAir() || !h.get(x, y, z).isSolidRender() || !h.in(land, x, y, z)) continue;
            boolean moss = h.get(x, y, z).is(Content.MURMUR_MOSS.get());
            BlockState what = switch (kind) {
                case LAMP_GARDENS_PLANTS -> !moss ? null : h.one(26) ? of(Content.BLOOM) : h.one(11) ? of(Content.LAMP_SPROUT) : of(Content.MURMUR_GRASS);
                case SILENT_SEA_PLANTS -> !moss ? null : h.one(9) ? of(Content.BLOOM) : h.one(2) ? of(Content.PALE_REED) : of(Content.MURMUR_GRASS);
                case CRYSTAL_DESERT_PLANTS -> of(Content.CRYSTAL_CLUSTER);
                case TITAN_OSSUARY_PLANTS -> h.one(2) ? of(Content.LAMP_SPROUT) : of(Content.PALE_REED);
                default -> h.get(x, y, z).is(Blocks.SCULK) ? h.one(8) ? Blocks.SCULK_SENSOR.defaultBlockState() : null : h.one(3) ? of(Content.LAMP_SPROUT) : null;
            };
            if (what != null) h.set(x, y + 1, z, what);
        }
        if (kind == Kind.TITAN_OSSUARY_PLANTS && h.one(5)) {
            // a lamp that has found its way between the ribs
            int x = h.x(), z = h.z(), y = h.floor(x, z);
            if (y > 57 && h.in(land, x, y, z) && h.wild(x, z, 7)) lamp(h, x, y, z, h.between(5, 10));
        }
    }
}
