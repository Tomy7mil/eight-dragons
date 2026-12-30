package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.Content;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A whole place. Draws it once and copies it chunk by chunk, with its people, their things and their animals. */
public final class PlacePiece extends StructurePiece {
    final Realm realm;

    PlacePiece(Kind kind, Race race, Faith faith, BlockPos centre, long seed) {
        super(Builds.PIECE.get(), 0, box(kind, centre));
        this.realm = new Realm(kind, race, faith, centre, seed);
    }

    /** a part of something greater */
    PlacePiece(Realm realm, BoundingBox part) {
        super(Builds.PIECE.get(), 0, part);
        this.realm = realm;
    }

    PlacePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(Builds.PIECE.get(), tag);
        this.realm = tag.read("realm", Realm.CODEC).orElseThrow();
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.store("realm", Realm.CODEC, this.realm);
    }

    static BoundingBox box(Kind kind, BlockPos c) {
        int r = Places.reach(kind);
        return new BoundingBox(c.getX() - r, c.getY() - Places.DOWN, c.getZ() - r, c.getX() + r, c.getY() + Places.up(kind), c.getZ() + r);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        var state = level.getLevel().getChunkSource().randomState();
        Site site = Sites.get(level.getLevel(), this.realm, generator.getSeaLevel(), new Relief(generator, state, level));
        long time = System.nanoTime();
        place(level, site, this.realm.centre(), this.realm, chunkBox, random);
        Sites.chunks.increment();
        Sites.time.add(System.nanoTime() - time);
    }

    /** what can be drawn on in the world. @param boxes gets all blocks that have more to them */
    static Mason.Canvas canvas(WorldGenLevel level, List<BlockPos> boxes) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return new Mason.Canvas() {
            @Override
            public BlockState get(int x, int y, int z) {
                return level.getBlockState(pos.set(x, y, z));
            }

            @Override
            public void set(int x, int y, int z, BlockState state) {
                if (level.isOutsideBuildHeight(pos.set(x, y, z))) return;
                level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
                if (!state.hasBlockEntity()) return;
                // some blocks say that they have one and then do not
                if (state.getBlock() instanceof EntityBlock block && block.newBlockEntity(pos.immutable(), state) == null) level.getChunk(pos).removeBlockEntity(pos);
                else boxes.add(pos.immutable());
            }

            @Override
            public int top(int x, int z) {
                return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            }

            @Override
            public int floor() {
                return level.getMinY();
            }
        };
    }

    /** the part of a place that lies in a box as broad as a chunk */
    static void place(WorldGenLevel level, Site site, BlockPos c, @Nullable Realm realm, BoundingBox box, RandomSource random) {
        int r = site.land.radius;
        List<BlockPos> boxes = new ArrayList<>();
        Mason.Canvas canvas = canvas(level, boxes);
        for (int x = Math.max(c.getX() - r, box.minX()); x <= Math.min(c.getX() + r, box.maxX()); x++) for (int z = Math.max(c.getZ() - r, box.minZ()); z <= Math.min(c.getZ() + r, box.maxZ()); z++) Mason.column(canvas, site, c, x, z);
        for (BlockPos at : boxes) {
            BlockEntity entity = level.getBlockEntity(at);
            BlockPos local = at.subtract(c);
            if (entity instanceof Container) {
                if (realm != null) entity.setData(Builds.OWNED, true);
                String loot = site.plan.loot.getOrDefault(local, "house_junk");
                if (entity instanceof RandomizableContainer) RandomizableContainer.setBlockEntityLootTable(level, random, at, ResourceKey.create(Registries.LOOT_TABLE, dragonrealms.DragonRealms.id("chests/" + loot)));
            } else if (entity instanceof SignBlockEntity sign && site.plan.signs.containsKey(local)) {
                SignText text = SignText.EMPTY.asMutable().setLine(1, Component.translatable("sign.dragon_realms." + site.plan.signs.get(local))).asImmutable();
                if (sign.getLevel() != null) for (SignTextSlot side : SignTextSlot.values()) sign.setText(text, side);
                else {
                    // while the world is being made a sign has no world to tell about it
                    TagValueOutput out = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
                    out.store("front_text", SignText.CODEC, text);
                    out.store("back_text", SignText.CODEC, text);
                    sign.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
                }
            }
        }
        for (Map.Entry<BlockPos, String> book : site.plan.books.entrySet()) {
            BlockPos at = book.getKey().offset(c);
            if (inside(box, at) && level.getBlockEntity(at) instanceof LecternBlockEntity lectern) lectern.setBook(Tales.book(book.getValue()));
        }
        if (realm != null) for (Plan.Spot spot : site.plan.spots) {
            BlockPos at = spot.at().offset(c);
            if (!inside(box, at) || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) continue;
            level.setBlock(at, Content.SPOT.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (level.getBlockEntity(at) instanceof SpotBlockEntity entity) entity.settle(realm, spot.job(), spot.race(), spot.home().offset(c));
        }
        for (Plan.Beast beast : site.plan.beasts) {
            BlockPos at = beast.at().offset(c);
            if (!inside(box, at)) continue;
            Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(beast.type())).create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (entity == null) continue;
            entity.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (entity instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
                mob.setPersistenceRequired();
            }
            level.addFreshEntityWithPassengers(entity);
        }
    }

    private static boolean inside(BoundingBox box, BlockPos at) {
        return at.getX() >= box.minX() && at.getX() <= box.maxX() && at.getZ() >= box.minZ() && at.getZ() <= box.maxZ();
    }
}
