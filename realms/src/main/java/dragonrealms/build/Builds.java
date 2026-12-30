package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dragonrealms.DragonRealms;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

/** What the villages and cities need in the registries. */
public final class Builds {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRealms.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonRealms.ID);

    public static final DeferredBlock<GateBlock> GATE = BLOCKS.registerBlock("portcullis", GateBlock::new, p -> p.mapColor(MapColor.METAL).sound(BlockSoundSets.IRON).strength(-1, 3600000).noLootTable().noOcclusion());
    /** a container that somebody lives from */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> OWNED = ATTACHMENTS.register("owned", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).build());

    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, DragonRealms.ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, DragonRealms.ID);
    static final DeferredHolder<StructureType<?>, StructureType<PlaceStructure>> STRUCTURE = STRUCTURES.register("place", () -> () -> PlaceStructure.CODEC);
    static final DeferredHolder<StructureType<?>, StructureType<SightStructure>> SIGHT = STRUCTURES.register("sight", () -> () -> SightStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> SIGHT_PIECE = PIECES.register("sight", () -> (StructurePieceType) SightPiece::new);
    private static final DeferredRegister<MapCodec<? extends StructurePlacement>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, DragonRealms.ID);
    static final DeferredHolder<StructurePieceType, StructurePieceType> ROAD = PIECES.register("road", () -> (StructurePieceType) RoadPiece::new);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("place", () -> PlacePiece::new);

    private Builds() {
    }

    public static void register(IEventBus bus) {
        PLACEMENTS.register("cluster", () -> ClusterPlacement.CODEC);
        Holy.source = dragonrealms.faith.Altars::block;
        Kit.gate = () -> GATE.get().defaultBlockState();
        for (DeferredRegister<?> register : List.of(BLOCKS, ATTACHMENTS, STRUCTURES, PIECES, PLACEMENTS)) register.register(bus);
        Ways.register(bus);
    }
}
