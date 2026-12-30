package dragonaether.block;

import dragonaether.Content;
import dragonaether.DragonAether;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;

/** The two groves: that of dawn, wide and warm, and that of dusk, high and blue. Everything that grows there, and what is made of its wood. */
public final class Groves {
    public static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, DragonAether.id("supports_grove_plants")), WART_SOIL = TagKey.create(Registries.BLOCK, DragonAether.id("supports_frost_wart"));

    /** All that one kind of tree gives. */
    public static final class Wood {
        public final boolean dawn;
        public final String name;
        public final DeferredBlock<GroveFloorBlock> floor;
        public final DeferredBlock<RotatedPillarBlock> stem, stripped, hyphae, strippedHyphae;
        public final DeferredBlock<Block> planks, frond, fanal;
        public final DeferredBlock<StairBlock> stairs;
        public final DeferredBlock<SlabBlock> slab;
        public final DeferredBlock<FenceBlock> fence;
        public final DeferredBlock<FenceGateBlock> gate;
        public final DeferredBlock<DoorBlock> door;
        public final DeferredBlock<TrapDoorBlock> trapdoor;
        public final DeferredBlock<PressurePlateBlock> plate;
        public final DeferredBlock<ButtonBlock> button;
        public final DeferredBlock<StandingSignBlock> sign;
        public final DeferredBlock<WallSignBlock> wallSign;
        public final DeferredBlock<CeilingHangingSignBlock> hangingSign;
        public final DeferredBlock<WallHangingSignBlock> wallHangingSign;
        public final DeferredBlock<ShelfBlock> shelf;
        public final DeferredBlock<SproutBlock> sprout;
        public final DeferredBlock<GrovePlantBlock> grass;

        private Wood(boolean dawn) {
            this.dawn = dawn;
            this.name = dawn ? "dawn" : "dusk";
            MapColor bark = dawn ? MapColor.TERRACOTTA_WHITE : MapColor.CLAY, wood = dawn ? MapColor.TERRACOTTA_ORANGE : MapColor.COLOR_BLUE, crown = dawn ? MapColor.COLOR_PINK : MapColor.COLOR_PURPLE;
            BlockSetType set = dawn ? BlockSetType.CRIMSON : BlockSetType.WARPED;
            WoodType type = new WoodType(DragonAether.ID + ":" + this.name, set, BlockSoundSets.NETHER_WOOD, BlockSoundSets.NETHER_WOOD_HANGING_SIGN, SoundEvents.NETHER_WOOD_FENCE_GATE_CLOSE, SoundEvents.NETHER_WOOD_FENCE_GATE_OPEN);
            this.floor = Content.block(this.name + "_nylium", p -> new GroveFloorBlock(dawn, p), p -> p.mapColor(crown).requiresCorrectToolForDrops().strength(0.4F).sound(BlockSoundSets.NYLIUM).randomTicks());
            this.stem = Content.block(this.name + "_stem", RotatedPillarBlock::new, p -> p.mapColor(bark).strength(2).sound(BlockSoundSets.STEM));
            this.stripped = Content.block("stripped_" + this.name + "_stem", RotatedPillarBlock::new, p -> p.mapColor(wood).strength(2).sound(BlockSoundSets.STEM));
            this.hyphae = Content.block(this.name + "_hyphae", RotatedPillarBlock::new, p -> p.mapColor(bark).strength(2).sound(BlockSoundSets.STEM));
            this.strippedHyphae = Content.block("stripped_" + this.name + "_hyphae", RotatedPillarBlock::new, p -> p.mapColor(wood).strength(2).sound(BlockSoundSets.STEM));
            this.planks = Content.block(this.name + "_planks", Block::new, p -> planks(p, wood));
            this.stairs = Content.block(this.name + "_stairs", p -> new StairBlock(this.planks.get().defaultBlockState(), p), p -> planks(p, wood));
            this.slab = Content.block(this.name + "_slab", SlabBlock::new, p -> planks(p, wood));
            this.fence = Content.block(this.name + "_fence", FenceBlock::new, p -> planks(p, wood));
            this.gate = Content.block(this.name + "_fence_gate", p -> new FenceGateBlock(type, p), p -> planks(p, wood).forceSolidOn());
            this.door = Content.block(this.name + "_door", p -> new DoorBlock(set, p), p -> p.mapColor(wood).strength(3).noOcclusion().pushReaction(PushReaction.POPPED));
            this.trapdoor = Content.block(this.name + "_trapdoor", p -> new TrapDoorBlock(set, p), p -> p.mapColor(wood).strength(3).noOcclusion().isValidSpawn((_, _, _, _) -> false));
            this.plate = Content.block(this.name + "_pressure_plate", p -> new PressurePlateBlock(set, p), p -> p.mapColor(wood).forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));
            this.button = Content.block(this.name + "_button", p -> new ButtonBlock(set, 30, p), p -> p.noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));
            this.sign = Content.bare(this.name + "_sign", p -> new StandingSignBlock(type, p), p -> board(p, wood));
            this.wallSign = Content.bare(this.name + "_wall_sign", p -> new WallSignBlock(type, p), p -> board(p, wood).overrideLootTable(this.sign.get().getLootTable()).overrideDescription(this.sign.get().getDescriptionId()));
            this.hangingSign = Content.bare(this.name + "_hanging_sign", p -> new CeilingHangingSignBlock(type, p), p -> board(p, bark));
            this.wallHangingSign = Content.bare(this.name + "_wall_hanging_sign", p -> new WallHangingSignBlock(type, p), p -> board(p, bark).overrideLootTable(this.hangingSign.get().getLootTable()).overrideDescription(this.hangingSign.get().getDescriptionId()));
            Content.ITEMS.registerItem(this.name + "_sign", p -> new StandingAndWallBlockItem(this.sign.get(), this.wallSign.get(), Direction.DOWN, p), p -> p.stacksTo(16).signText().useBlockDescriptionPrefix());
            Content.ITEMS.registerItem(this.name + "_hanging_sign", p -> new HangingSignItem(this.hangingSign.get(), this.wallHangingSign.get(), p), p -> p.stacksTo(16).signText().useBlockDescriptionPrefix());
            this.shelf = Content.bare(this.name + "_shelf", ShelfBlock::new, p -> p.mapColor(bark).instrument(NoteBlockInstrument.BASS).sound(BlockSoundSets.SHELF).strength(2, 3));
            Content.ITEMS.registerSimpleBlockItem(this.shelf, p -> p.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
            this.frond = Content.block(this.name + "_frond", Block::new, p -> p.mapColor(crown).strength(0.8F).sound(BlockSoundSets.WART_BLOCK));
            this.fanal = Content.block(this.name + "_fanal", Block::new, p -> p.mapColor(dawn ? MapColor.COLOR_ORANGE : MapColor.COLOR_LIGHT_BLUE).strength(1).sound(BlockSoundSets.SHROOMLIGHT).lightLevel(_ -> 15));
            this.sprout = Content.block(this.name + "_sprout", p -> new SproutBlock(dawn, p), p -> plant(p, crown).sound(BlockSoundSets.FUNGUS));
            this.grass = Content.block(this.name + "_grass", GrovePlantBlock::new, p -> plant(p, crown).replaceable().sound(BlockSoundSets.ROOTS).offsetType(BlockBehaviour.OffsetType.XZ));
        }
    }

    public static final Wood DAWN = new Wood(true), DUSK = new Wood(false);
    public static final List<Wood> BOTH = List.of(DAWN, DUSK);

    public static final DeferredBlock<GrovePlantBlock> DUSK_BLADES = Content.block("dusk_blades", GrovePlantBlock::new, p -> plant(p, MapColor.COLOR_PURPLE).replaceable().sound(BlockSoundSets.NETHER_SPROUTS).offsetType(BlockBehaviour.OffsetType.XZ));
    /** hangs from the vault and from the crowns of dawn, with small lights at its ends */
    public static final DeferredBlock<ClimbingBlocks.Fringe> FRINGE = Content.block("dawn_fringe", ClimbingBlocks.Fringe::new, p -> plant(p, MapColor.COLOR_PINK).randomTicks().sound(BlockSoundSets.WEEPING_VINES).lightLevel(_ -> 7));
    public static final DeferredBlock<ClimbingBlocks.FringeBody> FRINGE_BODY = Content.bare("dawn_fringe_plant", ClimbingBlocks.FringeBody::new, p -> plant(p, MapColor.COLOR_PINK).sound(BlockSoundSets.WEEPING_VINES));
    /** climbs from the floor of the grove of dusk */
    public static final DeferredBlock<ClimbingBlocks.Spiral> SPIRAL = Content.block("dusk_spiral", ClimbingBlocks.Spiral::new, p -> plant(p, MapColor.COLOR_PURPLE).randomTicks().sound(BlockSoundSets.WEEPING_VINES).lightLevel(_ -> 7));
    public static final DeferredBlock<ClimbingBlocks.SpiralBody> SPIRAL_BODY = Content.bare("dusk_spiral_plant", ClimbingBlocks.SpiralBody::new, p -> plant(p, MapColor.COLOR_PURPLE).sound(BlockSoundSets.WEEPING_VINES));
    public static final DeferredBlock<FrostWartBlock> FROST_WART = Content.BLOCKS.registerBlock("frost_wart", FrostWartBlock::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noCollision().randomTicks().sound(BlockSoundSets.NETHER_WART).pushReaction(PushReaction.POPPED).lightLevel(s -> s.getValue(FrostWartBlock.AGE) == 3 ? 5 : 0));
    public static final DeferredBlock<Block> WART_BLOCK = Content.block("frost_wart_block", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1).sound(BlockSoundSets.WART_BLOCK));

    static {
        Content.ITEMS.registerSimpleBlockItem(FROST_WART);
    }

    private Groves() {
    }

    public static void init(IEventBus bus) {
        bus.addListener(BlockEntityTypeAddBlocksEvent.class, event -> {
            for (Wood w : BOTH) {
                event.modify(BlockEntityTypes.SIGN, w.sign.get(), w.wallSign.get());
                event.modify(BlockEntityTypes.HANGING_SIGN, w.hangingSign.get(), w.wallHangingSign.get());
                event.modify(BlockEntityTypes.SHELF, w.shelf.get());
            }
        });
    }

    private static Properties board(Properties p, MapColor colour) {
        return p.mapColor(colour).instrument(NoteBlockInstrument.BASS).forceSolidOn().noCollision().strength(1);
    }

    private static Properties planks(Properties p, MapColor colour) {
        return p.mapColor(colour).strength(2, 3).sound(BlockSoundSets.NETHER_WOOD);
    }

    private static Properties plant(Properties p, MapColor colour) {
        return p.mapColor(colour).noCollision().instabreak().noOcclusion().pushReaction(PushReaction.POPPED);
    }
}
