package dragonaether.block;

import dragonaether.Content;
import dragonaether.DragonAether;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** What the Aether is made of: stone, bricks, ores, and the basalt that is there instead of quartz. */
public final class Ground {
    /** what nobody has built: here the mod may put or take something */
    public static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK, DragonAether.id("natural"));

    private static final UnaryOperator<Properties> RACK = stone(MapColor.SNOW, BlockSoundSets.NETHERRACK, 0.4F, 0.4F), BRICK = stone(MapColor.CLAY, BlockSoundSets.NETHER_BRICKS, 2, 6), WHITE = stone(MapColor.CLAY, BlockSoundSets.STONE, 1.5F, 6), POLISHED = stone(MapColor.CLAY, BlockSoundSets.STONE, 2, 6),
            BASALT = stone(MapColor.COLOR_BLACK, BlockSoundSets.BASALT, 0.8F, 0.8F), SMOOTH = stone(MapColor.COLOR_BLACK, BlockSoundSets.BASALT, 2, 6);

    // ---- aetherrack and its bricks
    public static final DeferredBlock<AetherrackBlock> AETHERRACK = Content.block("aetherrack", AetherrackBlock::new, RACK);
    public static final DeferredBlock<StairBlock> AETHERRACK_STAIRS = stairs("aetherrack_stairs", AETHERRACK, RACK);
    public static final DeferredBlock<SlabBlock> AETHERRACK_SLAB = Content.block("aetherrack_slab", SlabBlock::new, RACK);
    public static final DeferredBlock<WallBlock> AETHERRACK_WALL = Content.block("aetherrack_wall", WallBlock::new, RACK);
    public static final DeferredBlock<Block> BRICKS = Content.block("aether_bricks", Block::new, BRICK), CRACKED = Content.block("cracked_aether_bricks", Block::new, BRICK), CHISELED = Content.block("chiseled_aether_bricks", Block::new, BRICK), AZURE = Content.block("azure_aether_bricks", Block::new, p -> BRICK.apply(p).mapColor(MapColor.COLOR_BLUE));
    public static final DeferredBlock<StairBlock> BRICK_STAIRS = stairs("aether_brick_stairs", BRICKS, BRICK), AZURE_STAIRS = stairs("azure_aether_brick_stairs", AZURE, BRICK);
    public static final DeferredBlock<SlabBlock> BRICK_SLAB = Content.block("aether_brick_slab", SlabBlock::new, BRICK), AZURE_SLAB = Content.block("azure_aether_brick_slab", SlabBlock::new, BRICK);
    public static final DeferredBlock<WallBlock> BRICK_WALL = Content.block("aether_brick_wall", WallBlock::new, BRICK), AZURE_WALL = Content.block("azure_aether_brick_wall", WallBlock::new, BRICK);
    public static final DeferredBlock<FenceBlock> BRICK_FENCE = Content.block("aether_brick_fence", FenceBlock::new, BRICK);

    // ---- whitestone, of which the cowlings build
    public static final DeferredBlock<RotatedPillarBlock> WHITESTONE = Content.block("whitestone", RotatedPillarBlock::new, WHITE);
    public static final DeferredBlock<StairBlock> WHITESTONE_STAIRS = stairs("whitestone_stairs", WHITESTONE, WHITE);
    public static final DeferredBlock<SlabBlock> WHITESTONE_SLAB = Content.block("whitestone_slab", SlabBlock::new, WHITE);
    public static final DeferredBlock<WallBlock> WHITESTONE_WALL = Content.block("whitestone_wall", WallBlock::new, WHITE);
    public static final DeferredBlock<Block> SILVERED = Content.block("silvered_whitestone", Block::new, p -> WHITE.apply(p).sound(BlockSoundSets.GILDED_BLACKSTONE)), POLISHED_WHITESTONE = Content.block("polished_whitestone", Block::new, POLISHED), WHITESTONE_BRICKS = Content.block("polished_whitestone_bricks", Block::new, POLISHED),
            CRACKED_WHITESTONE = Content.block("cracked_polished_whitestone_bricks", Block::new, POLISHED), CHISELED_WHITESTONE = Content.block("chiseled_polished_whitestone", Block::new, POLISHED);
    public static final DeferredBlock<StairBlock> POLISHED_STAIRS = stairs("polished_whitestone_stairs", POLISHED_WHITESTONE, POLISHED), WHITESTONE_BRICK_STAIRS = stairs("polished_whitestone_brick_stairs", WHITESTONE_BRICKS, POLISHED);
    public static final DeferredBlock<SlabBlock> POLISHED_SLAB = Content.block("polished_whitestone_slab", SlabBlock::new, POLISHED), WHITESTONE_BRICK_SLAB = Content.block("polished_whitestone_brick_slab", SlabBlock::new, POLISHED);
    public static final DeferredBlock<WallBlock> POLISHED_WALL = Content.block("polished_whitestone_wall", WallBlock::new, POLISHED), WHITESTONE_BRICK_WALL = Content.block("polished_whitestone_brick_wall", WallBlock::new, POLISHED);
    public static final DeferredBlock<PressurePlateBlock> PLATE = Content.block("polished_whitestone_pressure_plate", p -> new PressurePlateBlock(BlockSetType.POLISHED_BLACKSTONE, p), p -> p.mapColor(MapColor.CLAY).forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<ButtonBlock> BUTTON = Content.block("polished_whitestone_button", p -> new ButtonBlock(BlockSetType.POLISHED_BLACKSTONE, 20, p), p -> p.noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));

    // ---- basalt of the sky, with all the shapes of quartz
    public static final DeferredBlock<Block> BASALT_BLOCK = Content.block("sky_basalt_block", Block::new, BASALT), BASALT_BRICKS = Content.block("sky_basalt_bricks", Block::new, BASALT), CHISELED_BASALT = Content.block("chiseled_sky_basalt", Block::new, BASALT), SMOOTH_BASALT = Content.block("smooth_sky_basalt", Block::new, SMOOTH);
    public static final DeferredBlock<RotatedPillarBlock> BASALT_PILLAR = Content.block("sky_basalt_pillar", RotatedPillarBlock::new, BASALT);
    public static final DeferredBlock<StairBlock> BASALT_STAIRS = stairs("sky_basalt_stairs", BASALT_BLOCK, BASALT), SMOOTH_STAIRS = stairs("smooth_sky_basalt_stairs", SMOOTH_BASALT, SMOOTH);
    public static final DeferredBlock<SlabBlock> BASALT_SLAB = Content.block("sky_basalt_slab", SlabBlock::new, BASALT), SMOOTH_SLAB = Content.block("smooth_sky_basalt_slab", SlabBlock::new, SMOOTH);

    // ---- ores
    public static final DeferredBlock<DropExperienceBlock> BASALT_ORE = Content.block("sky_basalt_ore", p -> new DropExperienceBlock(UniformInt.of(2, 5), p), stone(MapColor.SNOW, BlockSoundSets.NETHER_ORE, 3, 3));
    public static final DeferredBlock<SilverOreBlock> SILVER_ORE = Content.block("aether_silver_ore", SilverOreBlock::new, stone(MapColor.SNOW, BlockSoundSets.NETHER_GOLD_ORE, 3, 3));
    public static final DeferredBlock<RotatedPillarBlock> DEBRIS = Content.BLOCKS.registerBlock("celestial_debris", RotatedPillarBlock::new, stone(MapColor.COLOR_BLUE, BlockSoundSets.ANCIENT_DEBRIS, 30, 1200));
    public static final DeferredBlock<Block> AETHERITE_BLOCK = Content.BLOCKS.registerBlock("aetherite_block", Block::new, stone(MapColor.COLOR_BLUE, BlockSoundSets.NETHERITE_BLOCK, 50, 1200));

    // ---- the ground of the valley and of the deltas
    public static final DeferredBlock<AnimaSandBlock> ANIMA_SAND = Content.block("anima_sand", AnimaSandBlock::new, p -> p.mapColor(MapColor.SAND).strength(0.5F).speedFactor(1.15F).sound(BlockSoundSets.SOUL_SAND));
    public static final DeferredBlock<Block> ANIMA_SOIL = Content.block("anima_soil", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F).sound(BlockSoundSets.SOUL_SOIL));
    public static final DeferredBlock<RotatedPillarBlock> ICE_COLUMN = Content.block("ice_column", RotatedPillarBlock::new, stone(MapColor.ICE, BlockSoundSets.PACKED_ICE, 1.25F, 4.2F)), POLISHED_ICE_COLUMN = Content.block("polished_ice_column", RotatedPillarBlock::new, stone(MapColor.ICE, BlockSoundSets.PACKED_ICE, 1.25F, 4.2F));
    public static final DeferredBlock<RimeBlock> RIME = Content.block("rime_block", RimeBlock::new, p -> p.mapColor(MapColor.ICE).requiresCorrectToolForDrops().strength(0.5F).lightLevel(_ -> 7).sound(BlockSoundSets.ICE).isValidSpawn((_, _, _, type) -> type.fireImmune()));

    static {
        Content.ITEMS.registerSimpleBlockItem(DEBRIS, p -> p.fireResistant());
        Content.ITEMS.registerSimpleBlockItem(AETHERITE_BLOCK, p -> p.fireResistant());
    }

    private Ground() {
    }

    public static void init() {
    }

    private static UnaryOperator<Properties> stone(MapColor colour, ResourceKey<BlockSoundSet> sound, float hard, float firm) {
        return p -> p.mapColor(colour).requiresCorrectToolForDrops().strength(hard, firm).sound(sound);
    }

    private static DeferredBlock<StairBlock> stairs(String name, DeferredBlock<? extends Block> of, UnaryOperator<Properties> how) {
        return Content.block(name, (Function<Properties, StairBlock>) p -> new StairBlock(of.get().defaultBlockState(), p), how);
    }
}
