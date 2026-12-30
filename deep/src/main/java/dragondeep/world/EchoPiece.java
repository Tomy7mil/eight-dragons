package dragondeep.world;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.block.ShellBlock;
import dragondeep.block.VineBlock;
import dragondeep.mob.Hondura;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.LinkedHashMap;
import java.util.Map;

/** Copies a {@link Sketch} into the world, chunk by chunk, turned to one of four sides. */
public final class EchoPiece extends StructurePiece {
    private record Key(Place place, long seed) {
    }

    private static final Map<Key, Sketch> SKETCHES = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Sketch> eldest) {
            return this.size() > 6;
        }
    };

    private final Place place;
    private final BlockPos centre;
    private final long seed;
    private final Rotation turn;

    EchoPiece(Place place, BlockPos centre, long seed) {
        super(EchoStructure.PIECE.get(), 0, new BoundingBox(centre.getX() - place.radius, Math.max(1, centre.getY() - (place.hangs ? 110 : place.down)), centre.getZ() - place.radius, centre.getX() + place.radius, Math.min(250, centre.getY() + place.up), centre.getZ() + place.radius));
        this.place = place;
        this.centre = centre;
        this.seed = seed;
        this.turn = Rotation.values()[(int) Math.floorMod(seed >> 7, 4)];
    }

    EchoPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(EchoStructure.PIECE.get(), tag);
        this.place = Place.values()[Math.floorMod(tag.getIntOr("place", 0), Place.values().length)];
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.seed = tag.getLongOr("seed", 0);
        this.turn = Rotation.values()[(int) Math.floorMod(this.seed >> 7, 4)];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("place", this.place.ordinal());
        tag.putLong("centre", this.centre.asLong());
        tag.putLong("seed", this.seed);
    }

    /** Now and here, whatever the ground is like. */
    public static void build(ServerLevel level, Place place, BlockPos centre) {
        EchoPiece piece = new EchoPiece(place, centre, level.getRandom().nextLong());
        BoundingBox box = piece.getBoundingBox();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(c -> {
            level.getChunk(c.x(), c.z());
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), new BoundingBox(c.getMinBlockX(), level.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxY(), c.getMaxBlockZ()), c, centre);
        });
    }

    private Sketch sketch() {
        synchronized (SKETCHES) {
            return SKETCHES.computeIfAbsent(new Key(this.place, this.seed), k -> {
                Sketch s = new Sketch(k.place.radius, k.place.down, k.place.up, k.seed);
                k.place.draw(s);
                return s;
            });
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Sketch s = this.sketch();
        Rotation back = this.turn == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : this.turn == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : this.turn;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int cx = this.centre.getX(), cy = this.centre.getY(), cz = this.centre.getZ();
        for (int x = Math.max(cx - s.radius, chunkBox.minX()); x <= Math.min(cx + s.radius, chunkBox.maxX()); x++)
            for (int z = Math.max(cz - s.radius, chunkBox.minZ()); z <= Math.min(cz + s.radius, chunkBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - cx, 0, z - cz).rotate(back);
                BlockState lowest = null;
                int foot = 0;
                for (int y = -s.down; y <= s.up; y++) {
                    BlockState state = s.get(local.getX(), y, local.getZ());
                    if (state == null || level.isOutsideBuildHeight(pos.set(x, cy + y, z)) || level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
                    if (lowest == null && !state.isAir()) {
                        lowest = state;
                        foot = y;
                    }
                    level.setBlock(pos, state.rotate(this.turn), Block.UPDATE_CLIENTS);
                    if (state.getBlock() instanceof WallBlock || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof StairBlock) level.getChunk(pos).markPosForPostProcessing(pos);
                }
                // feet for what stands over a hollow
                if (lowest == null || foot > 0 || this.place.hangs || !lowest.isSolidRender()) continue;
                for (int y = foot - 1; y > foot - 40; y--) {
                    if (level.isOutsideBuildHeight(pos.set(x, cy + y, z)) || level.getBlockState(pos).isSolidRender()) break;
                    level.setBlock(pos, Content.ECHO_STONE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        for (Sketch.Mark mark : s.marks) {
            BlockPos at = this.centre.offset(mark.at().rotate(this.turn));
            if (chunkBox.isInside(at)) this.mark(level, at, mark.what(), new net.minecraft.world.level.levelgen.LegacyRandomSource(this.seed ^ mark.at().asLong()));
        }
    }

    private void mark(WorldGenLevel level, BlockPos at, String what, RandomSource dice) {
        int colon = what.indexOf(':');
        String kind = colon < 0 ? what : what.substring(0, colon), arg = colon < 0 ? "" : what.substring(colon + 1);
        switch (kind) {
            case "chest" -> {
                level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, this.turn.rotate(Direction.SOUTH)), Block.UPDATE_CLIENTS);
                RandomizableContainer.setBlockEntityLootTable(level, dice, at, ResourceKey.create(Registries.LOOT_TABLE, DragonDeep.id("chests/" + arg)));
            }
            case "shell" -> level.setBlock(at, Content.SHELL.get().defaultBlockState().setValue(ShellBlock.VOICE, 1 + dice.nextInt(ShellBlock.VOICES)), Block.UPDATE_CLIENTS);
            case "candle" -> {
                if (level.getBlockState(at).isAir()) level.setBlock(at, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + dice.nextInt(4)).setValue(CandleBlock.LIT, dice.nextInt(6) == 0), Block.UPDATE_CLIENTS);
            }
            case "sculk" -> {
                if (level.getBlockState(at).isAir()) level.setBlock(at, Blocks.SCULK_CATALYST.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            case "lantern" -> {
                BlockPos.MutableBlockPos p = at.mutable();
                int n = Integer.parseInt(arg);
                for (int i = 0; i < n && level.getBlockState(p).isAir(); i++, p.move(0, -1, 0)) level.setBlock(p, i == n - 1 ? Content.PALE_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true) : Blocks.IRON_CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            case "chain" -> {
                BlockPos.MutableBlockPos p = at.mutable();
                for (; p.getY() < 248 && level.getBlockState(p).isAir(); p.move(0, 1, 0)) level.setBlock(p, Blocks.IRON_CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // what one can climb has a light at its foot: from the ground nobody sees what hangs so high
            case "vine", "ladder" -> {
                BlockPos.MutableBlockPos p = at.mutable();
                int most = kind.equals("vine") ? 3 + dice.nextInt(7) : 140, n = 0;
                while (n < most && p.getY() - n > 8 && level.getBlockState(new BlockPos(at.getX(), at.getY() - n, at.getZ())).isAir()) n++;
                if (kind.equals("ladder")) {
                    BlockPos foot = new BlockPos(at.getX(), at.getY() - n + 1, at.getZ());
                    if (level.getBlockState(foot).isAir() && level.getBlockState(foot.below()).isSolidRender()) level.setBlock(foot, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true), Block.UPDATE_CLIENTS);
                    n = Math.max(0, n - 2);
                }
                for (int i = 0; i < n; i++) level.setBlock(p.set(at.getX(), at.getY() - i, at.getZ()), Content.LIGHT_VINE.get().defaultBlockState().setValue(VineBlock.TIP, i == n - 1).setValue(VineBlock.LIT, kind.equals("ladder")), Block.UPDATE_CLIENTS);
            }
            case "mob", "hondura" -> {
                String id = kind.equals("mob") ? arg : kind;
                if (!(BuiltInRegistries.ENTITY_TYPE.getValue(DragonDeep.id(id)).create(level.getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob)) return;
                mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, this.turn.rotate(Direction.SOUTH).toYRot(), 0);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
                if (mob instanceof Hondura her) her.settle(at);
                else mob.setPersistenceRequired();
                level.addFreshEntityWithPassengers(mob);
            }
            default -> {
            }
        }
    }
}
