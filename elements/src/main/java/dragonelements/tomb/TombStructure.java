package dragonelements.tomb;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.world.DangerousGeneration;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonelements.DragonElements;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Optional;

/** Looks for the ground of a {@link Tomb}: as seldom, and as far from where the world begins, as the mausoleum of ice. */
public final class TombStructure extends Structure implements DangerousGeneration {
    private static final MapCodec<TombStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), Tomb.CODEC.fieldOf("tomb").forGetter(s -> s.tomb), Codec.doubleRange(0, 1).optionalFieldOf("chance", 1.0).forGetter(s -> s.chance)).apply(i, TombStructure::new));
    public static final DeferredHolder<StructureType<?>, StructureType<TombStructure>> TYPE = DragonElements.STRUCTURES.register("mausoleum", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = DragonElements.PIECES.register("mausoleum", () -> TombPiece::new);

    private final Tomb tomb;
    /** what share of the places it takes, besides the one of all mausoleums */
    private final double chance;

    private TombStructure(StructureSettings settings, Tomb tomb, double chance) {
        super(settings);
        this.tomb = tomb;
        this.chance = chance;
    }

    public static void init() {
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (context.random().nextDouble() >= IafCommonConfig.INSTANCE.worldGen.generateMausoleumChance.getValue() * this.chance) return Optional.empty();
        int x = context.chunkPos().getBlockX(8), z = context.chunkPos().getBlockZ(8), sea = context.chunkGenerator().getSeaLevel();
        if (!this.isFarEnoughFromSpawn(new BlockPos(x, 1, z))) return Optional.empty();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE, sum = ground(context, x, z) * 2, r = this.tomb.radius() - 3;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 4, d = i < 8 ? r : r * 0.55;
            int y = ground(context, x + Mth.floor(Math.cos(a) * d), z + Mth.floor(Math.sin(a) * d));
            lowest = Math.min(lowest, y);
            highest = Math.max(highest, y);
            sum += y;
        }
        int y = Math.round(sum / 18F);
        Rotation turn = Rotation.getRandom(context.random());
        switch (this.tomb.place) {
            case SEA -> {
                if (highest > sea - 10 || lowest < sea - 34) return Optional.empty();
                y = sea;
            }
            case END -> {
                if (lowest < 40 || highest - lowest > this.tomb.slope) return Optional.empty();
            }
            case LAND -> {
                if (lowest < sea - 1 || highest - lowest > this.tomb.slope) return Optional.empty();
            }
        }
        if (this.tomb.place != Tomb.Place.SEA) {
            // the way in where the ground is level with the door, or a little lower: nobody has to dig
            int best = Integer.MAX_VALUE;
            for (Rotation t : Rotation.getShuffled(context.random())) {
                BlockPos door = TombPiece.door(this.tomb, 4).rotate(t);
                int off = ground(context, x + door.getX(), z + door.getZ()) - y, worth = off > 0 ? off * 2 : -off;
                if (off < -20) worth = 1000;
                if (worth < best) {
                    best = worth;
                    turn = t;
                }
            }
            if (best >= 24) return Optional.empty();
        }
        if (y + this.tomb.up() >= context.heightAccessor().getMaxY() || y - this.tomb.down() <= context.heightAccessor().getMinY() + 5) return Optional.empty();
        BlockPos centre = new BlockPos(x, y, z);
        long seed = context.random().nextLong();
        Rotation turned = turn;
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new TombPiece(this.tomb, centre, turned, seed))));
    }
}
