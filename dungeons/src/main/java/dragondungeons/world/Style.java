package dragondungeons.world;

import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import olympus.Theme;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** What a floor is built of and who lives there. */
public enum Style {
    CRYPT(Theme.SOUL, 0x3FE0D0, true, () -> new Blocks3(list(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE), list(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES), Blocks.POLISHED_DEEPSLATE, Blocks.BONE_BLOCK,
            Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.CYAN), Blocks.CHISELED_DEEPSLATE),
            "bone_guard:4:1:6", "ghoul:5:0:3", "necromancer:2:2:8", "minecraft:skeleton:3:0:3", "minecraft:zombie:3:0:2"),
    FROST(Theme.FROST, 0x9CDCFF, true, () -> new Blocks3(list(Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE), list(Blocks.POLISHED_DIORITE, Blocks.POLISHED_DIORITE, Blocks.SNOW_BLOCK), Blocks.POLISHED_ANDESITE, Blocks.STRIPPED_SPRUCE_LOG,
            Blocks.POLISHED_DIORITE_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.DIORITE_WALL, Blocks.SOUL_LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE), Blocks.BLUE_ICE),
            "frost_knight:3:2:9", "ice_wraith:4:0:4", "minecraft:stray:4:0:3", "minecraft:wolf:0:0:3"),
    ROOTS(Theme.VENOM, 0x8CE048, false, () -> new Blocks3(list(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.MOSSY_COBBLESTONE, Blocks.MOSS_BLOCK), list(Blocks.MOSS_BLOCK, Blocks.PACKED_MUD, Blocks.ROOTED_DIRT, Blocks.MOSSY_STONE_BRICKS), Blocks.MOSSY_STONE_BRICKS, Blocks.MANGROVE_LOG,
            Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_WALL, Blocks.LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.LIME), Blocks.SHROOMLIGHT),
            "thornling:5:0:1", "root_shaman:2:1:6", "minecraft:bogged:3:0:3", "minecraft:cave_spider:3:1:3"),
    SAND(Theme.EARTH, 0xFFC850, false, () -> new Blocks3(list(Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE), list(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE), Blocks.CUT_RED_SANDSTONE, Blocks.CHISELED_SANDSTONE,
            Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_WALL, Blocks.LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.ORANGE), Blocks.GOLD_BLOCK),
            "royal_mummy:3:1:6", "scorpion:4:0:4", "minecraft:husk:4:0:2", "minecraft:parched:3:0:3"),
    FORGE(Theme.FIRE, 0xFF7A20, false, () -> new Blocks3(list(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE), list(Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.SMOOTH_BASALT), Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.POLISHED_BASALT,
            Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_WALL, Blocks.LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.RED), Blocks.SHROOMLIGHT),
            "slag_golem:2:2:9", "forge_imp:5:0:3", "minecraft:blaze:2:1:4", "minecraft:magma_cube:2:0:3", "minecraft:wither_skeleton:3:1:4"),
    VOID(Theme.VOID, 0xC07CFF, true, () -> new Blocks3(list(Blocks.PURPUR_BLOCK, Blocks.PURPUR_BLOCK, Blocks.PURPUR_PILLAR), list(Blocks.END_STONE_BRICKS, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK), Blocks.OBSIDIAN, Blocks.PURPUR_PILLAR,
            Blocks.PURPUR_SLAB, Blocks.PURPUR_STAIRS, Blocks.END_STONE_BRICK_WALL, Blocks.SOUL_LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.PURPLE), Blocks.CRYING_OBSIDIAN),
            "void_stalker:4:0:6", "watcher:3:0:5", "minecraft:endermite:2:0:1", "minecraft:enderman:2:1:5"),
    ABYSS(Theme.WATER, 0x40B8FF, false, () -> new Blocks3(list(Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS), list(Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS), Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS,
            Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE_STAIRS, Blocks.PRISMARINE_WALL, Blocks.LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.BLUE), Blocks.SEA_LANTERN),
            "abyssal_guard:4:0:5", "minecraft:drowned:4:0:2", "ice_wraith:2:1:4", "watcher:1:2:5"),
    TOWER(Theme.GOLD, 0xFFD060, false, () -> new Blocks3(list(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS), list(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS), Blocks.CHISELED_STONE_BRICKS, Blocks.STRIPPED_DARK_OAK_LOG,
            Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_WALL, Blocks.LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.YELLOW), Blocks.CHISELED_BOOKSHELF),
            "living_armor:3:1:7", "gargoyle:3:0:5", "rogue_mage:3:1:6", "mimic:1:2:5", "minecraft:pillager:3:0:3", "minecraft:vindicator:2:1:5"),
    ECHO(Theme.SOUL, 0x7FE8E0, true, () -> new Blocks3(list(deep("echo_bricks"), deep("echo_bricks"), deep("polished_echo_stone"), deep("echo_stone")), list(deep("echo_tiles"), deep("echo_tiles"), deep("polished_echo_stone")), deep("polished_echo_stone"), deep("echo_pillar"),
            deep("echo_brick_slab"), deep("echo_brick_stairs"), deep("echo_brick_wall"), Blocks.SOUL_LANTERN, Blocks.STAINED_GLASS.pick(DyeColor.CYAN), deep("chiseled_echo")),
            "dragon_deep:listener:4:0:4", "dragon_deep:chorister:2:0:6", "dragon_deep:bell_golem:2:1:8", "dragon_deep:crystal_urchin:3:0:3", "minecraft:skeleton:2:0:3");

    /** walls and floors by chance; the rest, one block each */
    public record Blocks3(List<BlockState> walls, List<BlockState> floors, Block trim, Block pillar, Block slab, Block stairs, Block rail, Block lantern, Block glass, Block jewel) {
    }

    /** @param cost how much of the strength of a wave it takes; @param from the first floor, counted by difficulty, where it comes */
    public record Dweller(String id, int weight, int from, int cost) {
    }

    public final Theme theme;
    public final int color;
    final boolean souls;
    private final Supplier<Blocks3> source;
    private Blocks3 blocks;
    public final List<Dweller> dwellers;

    Style(Theme theme, int color, boolean souls, Supplier<Blocks3> source, String... dwellers) {
        this.theme = theme;
        this.color = color;
        this.souls = souls;
        this.source = source;
        this.dwellers = java.util.Arrays.stream(dwellers).map(s -> {
            String[] p = s.split(":");
            int n = p.length;
            return new Dweller((n > 4 ? p[0] : "dragon_dungeons") + ":" + p[n - 4], Integer.parseInt(p[n - 3]), Integer.parseInt(p[n - 2]), Integer.parseInt(p[n - 1]));
        }).filter(d -> d.weight > 0).toList();
    }

    private static List<BlockState> list(Block... blocks) {
        return java.util.Arrays.stream(blocks).map(Block::defaultBlockState).toList();
    }

    /** A block of the Echo, or one like it where that mod is not there. */
    private static Block deep(String name) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_deep", name)).orElse(Blocks.DEEPSLATE_BRICKS);
    }

    synchronized Blocks3 blocks() {
        if (this.blocks == null) this.blocks = this.source.get();
        return this.blocks;
    }

    BlockState pillar(Direction.Axis axis) {
        BlockState state = this.blocks().pillar.defaultBlockState();
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, axis) : state;
    }

    BlockState hanging() {
        return this.blocks().lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
