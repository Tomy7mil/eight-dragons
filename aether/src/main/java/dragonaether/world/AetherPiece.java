package dragonaether.world;

import dragonaether.DragonAether;
import dragonaether.mob.Cowling;
import dragonaether.world.draw.Places;
import dragonaether.world.draw.Sketch;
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
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.LinkedHashMap;
import java.util.Map;

/** Copies the drawing of one of the {@link Places} into the world, chunk by chunk, turned to one of four sides. */
public final class AetherPiece extends StructurePiece {
    private record Key(Places place, long seed) {
    }

    /** a drawing with its blocks, for each side it can be turned to */
    private record Plan(Sketch sketch, BlockState[] blocks) {
    }

    private static final Map<Key, Plan> PLANS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Plan> eldest) {
            return this.size() > 6;
        }
    };

    private final Places place;
    private final BlockPos centre;
    private final long seed;
    private final Rotation turn;

    AetherPiece(Places place, BlockPos centre, long seed) {
        super(AetherStructure.PIECE.get(), 0, new BoundingBox(centre.getX() - place.radius, centre.getY() - place.down - (place.above ? 0 : 40), centre.getZ() - place.radius, centre.getX() + place.radius, centre.getY() + place.up, centre.getZ() + place.radius));
        this.place = place;
        this.centre = centre;
        this.seed = seed;
        this.turn = turn(seed);
    }

    AetherPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(AetherStructure.PIECE.get(), tag);
        this.place = Places.values()[Math.floorMod(tag.getIntOr("place", 0), Places.values().length)];
        this.centre = BlockPos.of(tag.getLongOr("centre", 0));
        this.seed = tag.getLongOr("seed", 0);
        this.turn = turn(this.seed);
    }

    private static Rotation turn(long seed) {
        return Rotation.values()[(int) Math.floorMod(seed >> 7, 4L)];
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("place", this.place.ordinal());
        tag.putLong("centre", this.centre.asLong());
        tag.putLong("seed", this.seed);
    }

    /** Now and here, whatever the ground is like. */
    public static void build(ServerLevel level, Places place, BlockPos centre) {
        AetherPiece piece = new AetherPiece(place, centre, level.getRandom().nextLong());
        BoundingBox box = piece.getBoundingBox();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(c -> {
            level.getChunk(c.x(), c.z());
            piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), new BoundingBox(c.getMinBlockX(), level.getMinY(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxY(), c.getMaxBlockZ()), c, centre);
        });
    }

    private Plan plan() {
        synchronized (PLANS) {
            return PLANS.computeIfAbsent(new Key(this.place, this.seed), k -> {
                Sketch s = k.place.sketch(k.seed);
                BlockState[] blocks = new BlockState[s.names().size()];
                for (int i = 1; i < blocks.length; i++) blocks[i] = Palette.of(s.names().get(i)).rotate(this.turn);
                return new Plan(s, blocks);
            });
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Plan plan = this.plan();
        Sketch s = plan.sketch;
        Rotation back = this.turn == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : this.turn == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : this.turn;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int cx = this.centre.getX(), cy = this.centre.getY(), cz = this.centre.getZ();
        for (int x = Math.max(cx - s.radius, chunkBox.minX()); x <= Math.min(cx + s.radius, chunkBox.maxX()); x++)
            for (int z = Math.max(cz - s.radius, chunkBox.minZ()); z <= Math.min(cz + s.radius, chunkBox.maxZ()); z++) {
                BlockPos local = new BlockPos(x - cx, 0, z - cz).rotate(back);
                BlockState foot = null;
                for (int y = -s.down; y <= s.up; y++) {
                    int n = s.number(local.getX(), y, local.getZ());
                    if (n == 0 || level.isOutsideBuildHeight(pos.set(x, cy + y, z)) || level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
                    BlockState state = plan.blocks[n];
                    if (y <= -s.down + 1 && foot == null && state.isSolidRender()) foot = state;
                    level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    Block block = state.getBlock();
                    if (block instanceof WallBlock || block instanceof CrossCollisionBlock || block instanceof StairBlock) level.getChunk(pos).markPosForPostProcessing(pos);
                    else if (!state.getFluidState().isEmpty()) level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
                }
                // legs that go on until there is ground
                if (foot == null) continue;
                for (int y = -s.down - 1; y > -s.down - 45; y--) {
                    if (level.isOutsideBuildHeight(pos.set(x, cy + y, z)) || level.getBlockState(pos).isSolidRender()) break;
                    level.setBlock(pos, foot, Block.UPDATE_CLIENTS);
                }
            }
        for (Sketch.Mark mark : s.marks) {
            BlockPos drawn = new BlockPos(mark.x(), mark.y(), mark.z()), at = this.centre.offset(drawn.rotate(this.turn));
            if (chunkBox.isInside(at)) this.mark(level, at, mark.what(), new LegacyRandomSource(this.seed ^ drawn.asLong()));
        }
    }

    private void mark(WorldGenLevel level, BlockPos at, String what, RandomSource dice) {
        int colon = what.indexOf(':');
        String arg = what.substring(colon + 1);
        switch (what.substring(0, colon)) {
            case "chest" -> {
                level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, this.turn.rotate(Direction.SOUTH)), Block.UPDATE_CLIENTS);
                RandomizableContainer.setBlockEntityLootTable(level, dice, at, ResourceKey.create(Registries.LOOT_TABLE, DragonAether.id("chests/" + arg)));
            }
            case "cage" -> {
                level.setBlock(at, Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(at) instanceof SpawnerBlockEntity cage) cage.setEntityId(BuiltInRegistries.ENTITY_TYPE.getValue(DragonAether.id(arg)), dice);
            }
            case "mob" -> {
                boolean archer = arg.equals("cowling_archer"), small = arg.equals("cowling_calf");
                if (!(BuiltInRegistries.ENTITY_TYPE.getValue(DragonAether.id(archer || small ? "cowling" : arg)).create(level.getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob)) return;
                mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, dice.nextFloat() * 360, 0);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
                if (small) mob.setBaby(true);
                if (mob instanceof Cowling cowling) cowling.arm(archer);
                mob.setPersistenceRequired();
                level.addFreshEntityWithPassengers(mob);
            }
            default -> {
            }
        }
    }
}
