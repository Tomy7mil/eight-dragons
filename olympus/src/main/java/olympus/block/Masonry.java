package olympus.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.Olympus;
import olympus.boss.BossKind;
import olympus.mob.Guardian;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** All the blocks. */
public final class Masonry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Olympus.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Olympus.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Olympus.ID);

    /** in the order of the creative tab */
    public static final Map<String, DeferredItem<BlockItem>> ALL = new LinkedHashMap<>();
    private static final Map<String, DeferredBlock<? extends Block>> BY_NAME = new LinkedHashMap<>();

    private static final UnaryOperator<Properties> MARBLE = p -> p.mapColor(MapColor.QUARTZ).strength(1.8F, 8).requiresCorrectToolForDrops().sound(BlockSoundSets.CALCITE),
            STYGIAN = p -> p.mapColor(MapColor.COLOR_BLACK).strength(3, 12).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE_TILES).lightLevel(_ -> 2),
            RUNE = p -> p.mapColor(MapColor.COLOR_GRAY).strength(2.4F, 10).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE),
            TIMBER = p -> p.mapColor(MapColor.WOOD).strength(2, 4).sound(BlockSoundSets.WOOD),
            BRONZE = p -> p.mapColor(MapColor.COLOR_ORANGE).strength(4, 12).requiresCorrectToolForDrops().sound(BlockSoundSets.COPPER);

    static {
        for (String stone : new String[]{"marble", "stygian_marble", "runestone"}) {
            UnaryOperator<Properties> p = stone.equals("marble") ? MARBLE : stone.equals("runestone") ? RUNE : STYGIAN;
            plain(stone, p);
            shapes("polished_" + stone, "polished_" + stone, p, false);
            shapes(stone + "_bricks", stone + "_brick", p, true);
            plain("cracked_" + stone + "_bricks", p);
            plain("mossy_" + stone + "_bricks", p);
            shapes(stone + "_tiles", stone + "_tile", p, false);
            plain(stone + "_frieze", p);
            block(stone + "_column", ColumnBlock::new, p);
        }
        block("carved_beam", net.minecraft.world.level.block.RotatedPillarBlock::new, TIMBER);
        shapes("pine_shingles", "pine_shingle", TIMBER, false);
        plain("painted_frieze", MARBLE);
        plain("marble_mosaic", MARBLE);
        shapes("roof_tiles", "roof_tile", p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.6F, 6).requiresCorrectToolForDrops().sound(BlockSoundSets.MUD_BRICKS), false);
        plain("celestial_bronze_block", BRONZE);
        shapes("bronze_plates", "bronze_plate", BRONZE, false);
        plain("bronze_frieze", BRONZE);
        block("bronze_grate", net.minecraft.world.level.block.TransparentBlock::new, p -> BRONZE.apply(p).noOcclusion().isValidSpawn((_, _, _, _) -> false).isRedstoneConductor((_, _, _) -> false).isSuffocating((_, _, _) -> false).isViewBlocking((_, _, _, _) -> false));
    }

    public static final DeferredBlock<BrazierBlock> GREEK_BRAZIER = block("greek_brazier", BrazierBlock::new, p -> BRONZE.apply(p).noOcclusion().lightLevel(_ -> 15)),
            SOUL_BRAZIER = block("soul_brazier", BrazierBlock::new, p -> BRONZE.apply(p).noOcclusion().lightLevel(_ -> 12));
    public static final DeferredBlock<AmphoraBlock> AMPHORA = block("amphora", AmphoraBlock::new,
            p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.2F, 0).sound(BlockSoundSets.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<AltarBlock> ALTAR = block("altar_of_the_gods", AltarBlock::new, p -> MARBLE.apply(p).strength(4, 1200).noOcclusion().lightLevel(_ -> 9));

    public static final Map<BossKind, DeferredBlock<StatueBlock>> TROPHIES = new EnumMap<>(BossKind.class);
    public static final Map<Guardian.Kind, DeferredBlock<StatueBlock>> STATUES = new EnumMap<>(Guardian.Kind.class);

    static {
        for (BossKind kind : BossKind.values())
            TROPHIES.put(kind, block(kind.id() + "_trophy", p -> new StatueBlock(p, kind.id(), kind), p -> MARBLE.apply(p).noOcclusion().lightLevel(_ -> 5), kind.tier == 3 ? Rarity.EPIC : Rarity.RARE));
        for (Guardian.Kind kind : Guardian.Kind.values())
            STATUES.put(kind, block("petrified_" + kind.id(), p -> new StatueBlock(p, kind.id(), null), p -> MARBLE.apply(p).sound(BlockSoundSets.STONE).noOcclusion(), Rarity.COMMON));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StatueBlockEntity>> STATUE = ENTITIES.register("statue",
            () -> new BlockEntityType<>(StatueBlockEntity::new, Stream.concat(TROPHIES.values().stream(), STATUES.values().stream()).map(DeferredBlock::get).collect(Collectors.toSet())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarBlockEntity>> ALTAR_ENTITY = ENTITIES.register("altar_of_the_gods", () -> new BlockEntityType<>(AltarBlockEntity::new, Set.of(ALTAR.get())));

    private Masonry() {
    }

    public static Block get(String name) {
        return BY_NAME.get(name).get();
    }

    private static void plain(String name, UnaryOperator<Properties> properties) {
        block(name, Block::new, properties);
    }

    /** the block and what is cut out of it */
    private static void shapes(String name, String one, UnaryOperator<Properties> properties, boolean wall) {
        DeferredBlock<Block> full = block(name, Block::new, properties);
        block(one + "_stairs", p -> new StairBlock(full.get().defaultBlockState(), p), properties);
        block(one + "_slab", SlabBlock::new, properties);
        if (wall) block(one + "_wall", WallBlock::new, properties);
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<Properties, T> make, UnaryOperator<Properties> properties) {
        return block(name, make, properties, Rarity.COMMON);
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<Properties, T> make, UnaryOperator<Properties> properties, Rarity rarity) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, make, properties);
        BY_NAME.put(name, block);
        ALL.put(name, ITEMS.registerSimpleBlockItem(name, block, p -> p.rarity(rarity)));
        return block;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}
