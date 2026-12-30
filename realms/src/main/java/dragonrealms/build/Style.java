package dragonrealms.build;

import dragonheroes.Race;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What the houses of a lineage are made of. Everything is text as in commands; roofs, floors and trims are families of blocks
 * that have stairs and slabs.
 */
final class Style implements Cloneable {
    /** mixes for the feet of the walls, for the ground floor and for the ones over it */
    String foot = "cobblestone*3,mossy_cobblestone,stone", wall = "cobblestone*2,stone_bricks,andesite", upper = "calcite*4,polished_calcite";
    /** the wood that shows in the walls; null for none */
    String frame = "stripped_dark_oak_log";
    String floor = "oak_planks", roof = "dark_oak_planks", rake = "spruce_planks", trim = "stone_bricks";
    /** the wood around the street lamps, or null for plain lanterns */
    String shade;
    String door = "oak_door", shutter = "spruce_trapdoor", fence = "spruce_fence", gate = "spruce_fence_gate", glass = "glass_pane", lamp = "lantern", rail = "cobblestone_wall", post = "spruce_fence";
    String path = "dirt_path*4,gravel*2,coarse_dirt", square = "cobblestone*2,stone_bricks*2,andesite,gravel", step = "cobblestone";
    String chimney = "bricks";
    List<String> beds = List.of("red", "blue", "green"), rugs = List.of("red", "brown", "light_gray");
    List<String> flowers = List.of("poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet", "allium");
    String trunk = "oak_log", leaf = "oak_leaves", bush = "oak_leaves*3,flowering_azalea_leaves";
    /** top, under it and deep down, where the world has nothing better */
    String turf = "grass_block", soil = "dirt", rock = "stone";
    String wood = "oak", dark = "spruce";
    /** steepness of the roofs: 1 is a stair each block */
    double pitch = 1;
    /** of the black faith, and of the white one */
    boolean grim, bright;
    String banner = "red";
    /** other colours that some houses have */
    List<String> roofs = List.of(), uppers = List.of();

    /** a little different for every house */
    Style vary(net.minecraft.util.RandomSource dice) {
        try {
            Style s = (Style) this.clone();
            if (!this.roofs.isEmpty() && dice.nextInt(5) > 1) s.roof = this.roofs.get(dice.nextInt(this.roofs.size()));
            if (!this.uppers.isEmpty() && dice.nextInt(5) > 1) s.upper = this.uppers.get(dice.nextInt(this.uppers.size()));
            return s;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    BlockState of(String text) {
        return Kit.of(text);
    }

    private Style() {
    }

    private Style with(java.util.function.Consumer<Style> change) {
        change.accept(this);
        return this;
    }

    private Style woods(String light, String dark) {
        this.wood = light;
        this.dark = dark;
        this.floor = light + "_planks";
        this.shutter = dark + "_trapdoor";
        this.door = dark + "_door";
        this.fence = dark + "_fence";
        this.gate = dark + "_fence_gate";
        this.post = dark + "_fence";
        return this;
    }

    static final Map<Race, List<Style>> OF = new EnumMap<>(Race.class);

    private static void put(Race race, Style... styles) {
        OF.put(race, Arrays.asList(styles));
    }

    static {
        put(Race.HUMAN, new Style().with(s -> {
            s.roofs = List.of("spruce_planks", "bricks", "deepslate_tiles", "dark_oak_planks");
            s.uppers = List.of("smooth_sandstone*3,sandstone", "white_terracotta", "mud_bricks", "yellow_terracotta*2,white_terracotta");
        }), new Style().with(s -> {
            s.woods("spruce", "dark_oak");
            s.upper = "calcite*3,diorite";
            s.roof = "bricks";
            s.rake = "dark_oak_planks";
            s.frame = "dark_oak_log";
            s.beds = List.of("blue", "white", "cyan");
        }), new Style().with(s -> {
            s.woods("birch", "oak");
            s.upper = "white_terracotta*3,smooth_sandstone";
            s.frame = "stripped_oak_log";
            s.roof = "spruce_planks";
            s.rake = "oak_planks";
            s.wall = "stone_bricks*2,cobblestone,mossy_stone_bricks";
        }));
        put(Race.ELF, new Style().with(s -> {
            s.woods("birch", "pale_oak");
            s.foot = "calcite*2,polished_calcite,mossy_stone_bricks";
            s.wall = "polished_calcite,calcite,polished_calcite_bricks";
            s.upper = "birch_planks";
            s.frame = "stripped_pale_oak_log";
            s.roof = "warped_planks";
            s.rake = "pale_oak_planks";
            s.trim = "polished_calcite_bricks";
            s.glass = "light_blue_stained_glass_pane";
            s.rail = "polished_calcite_brick_wall";
            s.path = "moss_block*2,dirt_path*2,rooted_dirt";
            s.square = "polished_calcite_bricks*2,moss_block,calcite";
            s.step = "polished_calcite_brick";
            s.chimney = "polished_calcite_bricks";
            s.beds = List.of("lime", "white", "light_blue");
            s.rugs = List.of("lime", "white", "green");
            s.flowers = List.of("lily_of_the_valley", "blue_orchid", "allium", "azure_bluet", "pink_tulip");
            s.trunk = "oak_wood";
            s.leaf = "azalea_leaves";
            s.bush = "azalea_leaves*2,flowering_azalea_leaves";
            s.banner = "green";
        }));
        put(Race.DWARF, new Style().with(s -> {
            s.woods("spruce", "dark_oak");
            s.foot = "deepslate_bricks*2,cobbled_deepslate";
            s.wall = "stone_bricks*3,cracked_stone_bricks,tuff_bricks";
            s.upper = "tuff_bricks*2,stone_bricks";
            s.frame = "polished_deepslate";
            s.roof = "deepslate_tiles";
            s.rake = "polished_deepslate";
            s.trim = "polished_deepslate";
            s.glass = "orange_stained_glass_pane";
            s.rail = "stone_brick_wall";
            s.path = "gravel*2,cobblestone*2,andesite";
            s.square = "polished_andesite*2,stone_bricks*2,polished_deepslate";
            s.step = "stone_brick";
            s.chimney = "deepslate_bricks";
            s.beds = List.of("orange", "red", "gray");
            s.rugs = List.of("orange", "red", "gray");
            s.trunk = "spruce_log";
            s.leaf = "spruce_leaves";
            s.bush = "spruce_leaves";
            s.pitch = 0.5;
            s.banner = "orange";
        }));
        put(Race.ORC, new Style().with(s -> {
            s.woods("spruce", "mangrove");
            s.foot = "coarse_dirt,packed_mud,cobblestone";
            s.wall = "stripped_spruce_wood*2,spruce_planks";
            s.upper = "brown_wool*2,terracotta";
            s.frame = "spruce_log";
            s.roof = "brown_wool";
            s.rake = "spruce_planks";
            s.trim = "packed_mud";
            s.rail = "cobblestone_wall";
            s.path = "coarse_dirt*3,packed_mud,gravel";
            s.square = "coarse_dirt*3,packed_mud*2,gravel";
            s.step = "mud_brick";
            s.chimney = "cobblestone";
            s.lamp = "lantern";
            s.beds = List.of("brown", "red");
            s.rugs = List.of("brown", "red", "orange");
            s.flowers = List.of("dead_bush", "short_dry_grass");
            s.trunk = "acacia_log";
            s.leaf = "acacia_leaves";
            s.bush = "dead_bush";
            s.banner = "red";
        }));
        put(Race.DRAGONBORN, new Style().with(s -> {
            s.woods("mangrove", "dark_oak");
            s.foot = "blackstone*2,polished_blackstone_bricks,smooth_basalt";
            s.wall = "polished_blackstone_bricks*3,cracked_polished_blackstone_bricks";
            s.upper = "red_terracotta";
            s.frame = "stripped_mangrove_log";
            s.roof = "cinnabar_bricks";
            s.rake = "polished_blackstone";
            s.trim = "polished_blackstone";
            s.glass = "orange_stained_glass_pane";
            s.rail = "polished_blackstone_brick_wall";
            s.path = "gravel,smooth_basalt,blackstone,tuff";
            s.square = "polished_blackstone_bricks*2,smooth_basalt,blackstone";
            s.step = "polished_blackstone_brick";
            s.chimney = "polished_blackstone_bricks";
            s.beds = List.of("red", "orange", "black");
            s.rugs = List.of("red", "black", "orange");
            s.flowers = List.of("torchflower", "red_tulip", "poppy");
            s.trunk = "mangrove_log";
            s.leaf = "red_poplar_leaves";
            s.bush = "red_poplar_leaves";
            s.banner = "red";
        }));
        put(Race.FELINE, new Style().with(s -> {
            s.woods("acacia", "jungle");
            s.foot = "sandstone*2,cut_sandstone";
            s.wall = "smooth_sandstone*3,sandstone,white_terracotta";
            s.upper = "white_terracotta*2,smooth_sandstone*2,orange_terracotta";
            s.frame = null;
            s.floor = "smooth_sandstone";
            s.roof = "acacia_planks";
            s.rake = "smooth_sandstone";
            s.trim = "cut_sandstone";
            s.glass = "orange_stained_glass_pane";
            s.rail = "sandstone_wall";
            s.path = "sand*2,smooth_sandstone,sandstone";
            s.square = "smooth_sandstone*3,cut_sandstone,terracotta";
            s.step = "sandstone";
            s.chimney = "mud_bricks";
            s.beds = List.of("orange", "magenta", "yellow", "cyan");
            s.rugs = List.of("orange", "magenta", "yellow", "red", "cyan");
            s.flowers = List.of("dead_bush", "orange_tulip", "allium");
            s.trunk = "jungle_log";
            s.leaf = "jungle_leaves";
            s.bush = "jungle_leaves";
            s.turf = "sand";
            s.soil = "sandstone";
            s.rock = "sandstone";
            s.banner = "orange";
        }));
        put(Race.LYCAN, new Style().with(s -> {
            s.woods("spruce", "dark_oak");
            s.foot = "cobblestone*2,mossy_cobblestone*2,stone";
            s.wall = "spruce_log[axis=x]*2,stripped_spruce_log[axis=x]";
            s.upper = "spruce_planks*2,dark_oak_planks";
            s.frame = "dark_oak_log";
            s.roof = "spruce_planks";
            s.rake = "dark_oak_planks";
            s.path = "podzol*2,dirt_path*2,coarse_dirt";
            s.square = "mossy_cobblestone*2,podzol,gravel,cobblestone";
            s.chimney = "cobblestone";
            s.beds = List.of("gray", "brown", "white");
            s.rugs = List.of("gray", "white", "brown");
            s.flowers = List.of("fern", "brown_mushroom", "lily_of_the_valley");
            s.trunk = "dark_oak_log";
            s.leaf = "dark_oak_leaves";
            s.bush = "spruce_leaves,dark_oak_leaves";
            s.banner = "light_blue";
        }));
        put(Race.TIEFLING, new Style().with(s -> {
            s.woods("crimson", "dark_oak");
            s.shade = "crimson";
            s.foot = "blackstone*2,cobbled_deepslate";
            s.wall = "deepslate_bricks*2,deepslate_tiles,polished_blackstone_bricks";
            s.upper = "black_terracotta*2,gray_terracotta";
            s.uppers = List.of("deepslate_tiles*2,deepslate_bricks", "black_terracotta,gray_terracotta", "gray_concrete*2,black_terracotta");
            s.frame = "dark_oak_log";
            s.floor = "crimson_planks";
            s.roof = "purple_concrete";
            s.roofs = List.of("purple_concrete", "purple_concrete", "deepslate_tiles", "crimson_planks");
            s.rake = "dark_oak_planks";
            s.trim = "polished_deepslate";
            s.glass = "red_stained_glass_pane";
            s.rail = "deepslate_brick_wall";
            s.path = "gravel,cobbled_deepslate,tuff,coarse_dirt";
            s.square = "deepslate_tiles*2,cobbled_deepslate,deepslate_bricks";
            s.step = "deepslate_brick";
            s.chimney = "red_nether_bricks";
            s.beds = List.of("purple", "red", "black");
            s.rugs = List.of("purple", "red", "magenta");
            s.flowers = List.of("allium", "closed_eyeblossom", "red_tulip");
            s.trunk = "dark_oak_log";
            s.leaf = "red_poplar_leaves";
            s.bush = "red_poplar_leaves,dark_oak_leaves";
            s.pitch = 2;
            s.banner = "purple";
        }));
        put(Race.TRITON, new Style().with(s -> {
            s.woods("warped", "warped");
            s.foot = "dark_prismarine*2,prismarine_bricks";
            s.wall = "prismarine_bricks*3,prismarine";
            s.upper = "prismarine_bricks*2,prismarine,pink_terracotta";
            s.frame = null;
            s.floor = "warped_planks";
            s.roof = "dark_prismarine";
            s.rake = "prismarine_bricks";
            s.trim = "dark_prismarine";
            s.glass = "light_blue_stained_glass";
            s.lamp = "sea_lantern";
            s.rail = "prismarine_wall";
            s.path = "prismarine_bricks*2,dark_prismarine";
            s.square = "prismarine_bricks*2,dark_prismarine,prismarine";
            s.step = "prismarine_brick";
            s.chimney = "prismarine_bricks";
            s.beds = List.of("cyan", "light_blue", "pink");
            s.rugs = List.of("cyan", "light_blue", "white");
            s.turf = "sand";
            s.soil = "sand";
            s.banner = "cyan";
        }));
        put(Race.FAE, new Style().with(s -> {
            s.woods("cherry", "cherry");
            s.foot = "moss_block";
            s.wall = "mushroom_stem";
            s.upper = "mushroom_stem";
            s.frame = null;
            s.roof = "cherry_planks";
            s.rake = "pink_wool";
            s.trim = "stripped_cherry_log";
            s.glass = "pink_stained_glass_pane";
            s.path = "moss_block*3,rooted_dirt,dirt_path";
            s.square = "moss_block*3,pink_wool,dirt_path*2";
            s.step = "cherry";
            s.rail = "calcite_wall";
            s.beds = List.of("pink", "light_blue", "yellow", "lime");
            s.rugs = List.of("pink", "light_blue", "yellow", "lime", "magenta");
            s.flowers = List.of("pink_tulip", "allium", "lily_of_the_valley", "azure_bluet", "torchflower", "cornflower", "orange_tulip");
            s.trunk = "cherry_log";
            s.leaf = "cherry_leaves";
            s.bush = "flowering_azalea_leaves,cherry_leaves";
            s.banner = "pink";
        }));
        put(Race.REVENANT, new Style().with(s -> {
            s.woods("pale_oak", "dark_oak");
            s.foot = "cobbled_deepslate*2,mossy_cobblestone,cobblestone";
            s.wall = "stone_bricks*2,cracked_stone_bricks*2,mossy_stone_bricks,andesite";
            s.upper = "andesite*2,cobblestone,tuff";
            s.uppers = List.of("tuff*2,tuff_bricks", "cobblestone*2,mossy_cobblestone,andesite", "stone_bricks,cracked_stone_bricks*2,mossy_stone_bricks");
            s.frame = "stripped_dark_oak_log";
            s.floor = "dark_oak_planks";
            s.roof = "deepslate_tiles";
            s.rake = "dark_oak_planks";
            s.trim = "polished_andesite";
            s.glass = "gray_stained_glass_pane";
            s.lamp = "soul_lantern";
            s.rail = "mossy_stone_brick_wall";
            s.path = "gravel*2,coarse_dirt,soul_soil";
            s.square = "cracked_stone_bricks,mossy_cobblestone,gravel,cobblestone";
            s.chimney = "stone_bricks";
            s.beds = List.of("gray", "light_gray", "black", "cyan");
            s.rugs = List.of("gray", "black", "cyan");
            s.flowers = List.of("closed_eyeblossom", "dead_bush", "white_tulip");
            s.trunk = "pale_oak_log";
            s.leaf = "pale_oak_leaves";
            s.bush = "pale_oak_leaves";
            s.pitch = 2;
            s.banner = "gray";
        }));
        put(Race.STONEKIN, new Style().with(s -> {
            s.woods("spruce", "dark_oak");
            s.foot = "stone*2,tuff,mossy_cobblestone";
            s.wall = "stone*2,andesite*2,mossy_cobblestone,tuff";
            s.upper = "tuff*2,andesite,stone";
            s.frame = null;
            s.floor = "polished_tuff";
            s.roof = "tuff_bricks";
            s.rake = "polished_tuff";
            s.trim = "polished_tuff";
            s.glass = "cyan_stained_glass_pane";
            s.rail = "tuff_brick_wall";
            s.path = "moss_block,gravel*2,stone,andesite";
            s.square = "tuff_bricks*2,moss_block,polished_tuff";
            s.step = "tuff_brick";
            s.chimney = "tuff_bricks";
            s.beds = List.of("gray", "cyan", "green");
            s.rugs = List.of("gray", "green", "cyan");
            s.flowers = List.of("fern", "azure_bluet", "moss_carpet");
            s.trunk = "azalea";
            s.leaf = "azalea_leaves";
            s.bush = "azalea_leaves";
            s.banner = "gray";
        }));
    }

    static final Style CATHOLIC = new Style().with(s -> {
        s.bright = true;
        s.woods("oak", "spruce");
        s.foot = "sandstone*2,cut_sandstone,smooth_sandstone";
        s.wall = "smooth_sandstone*2,sandstone,cut_sandstone";
        s.upper = "calcite*3,white_terracotta";
        s.frame = "stripped_oak_log";
        s.roof = "bricks";
        s.rake = "oak_planks";
        s.trim = "polished_calcite_bricks";
        s.rail = "sandstone_wall";
        s.path = "smooth_sandstone,cobblestone,andesite,gravel,polished_andesite";
        s.square = "polished_calcite_bricks*2,smooth_sandstone*2,polished_andesite";
        s.step = "sandstone";
        s.chimney = "bricks";
        s.beds = List.of("white", "yellow", "blue", "red");
        s.rugs = List.of("red", "yellow", "white");
        s.banner = "white";
    }), SATANIC = new Style().with(s -> {
        s.grim = true;
        s.woods("dark_oak", "dark_oak");
        s.foot = "blackstone*3,polished_blackstone_bricks";
        s.wall = "polished_blackstone_bricks*2,deepslate_bricks*2,blackstone";
        s.upper = "gray_terracotta*2,black_terracotta,deepslate_bricks";
        s.frame = "dark_oak_log";
        s.roof = "deepslate_tiles";
        s.rake = "red_nether_bricks";
        s.trim = "polished_blackstone";
        s.glass = "red_stained_glass_pane";
        s.rail = "polished_blackstone_brick_wall";
        s.path = "gravel,blackstone,cobbled_deepslate,basalt";
        s.square = "polished_blackstone_bricks*2,deepslate_tiles*2,cracked_polished_blackstone_bricks";
        s.step = "polished_blackstone_brick";
        s.chimney = "red_nether_bricks";
        s.beds = List.of("red", "black", "purple");
        s.rugs = List.of("red", "black");
        s.flowers = List.of("closed_eyeblossom", "red_tulip", "crimson_fungus");
        s.trunk = "dark_oak_log";
        s.leaf = "red_poplar_leaves";
        s.bush = "red_poplar_leaves";
        s.banner = "black";
    });

    // ---- since version 20: no two places have quite the same stones

    private Style copy() {
        try {
            return (Style) this.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    /** What a lineage builds with on the land where a place stands, and as rich and old as it is. Always the same for the same seed. */
    static Style suit(Race race, dragonrealms.realm.Faith faith, dragonrealms.realm.Kind kind, Design design, long seed) {
        net.minecraft.util.RandomSource dice = new net.minecraft.world.level.levelgen.LegacyRandomSource(seed * 31 + 7);
        boolean crown = kind == dragonrealms.realm.Kind.CITY || kind == dragonrealms.realm.Kind.KINGDOM && race == Race.HUMAN;
        List<Style> all = crown ? List.of(faith == dragonrealms.realm.Faith.SATANIC ? SATANIC : CATHOLIC) : OF.get(race);
        Style s = all.get(dice.nextInt(all.size())).copy();
        if (crown) s.city(faith == dragonrealms.realm.Faith.SATANIC, design, dice);
        else switch (race) {
            case HUMAN -> s.human(design, dice);
            case ELF -> s.elf(design, dice);
            case DWARF -> s.dwarf(design, dice);
            case ORC -> s.orc(design, dice);
            case FELINE -> s.feline(design, dice);
            case LYCAN -> s.lycan(design, dice);
            case TIEFLING -> s.tiefling(design, dice);
            case DRAGONBORN -> s.dragonborn(design, dice);
            case REVENANT -> s.revenant(design, dice);
            case STONEKIN -> s.stonekin(design, dice);
            default -> {
            }
        }
        s.wild(race, design, dice);
        if (design.wealth() == 0 && !crown) {
            s.square = switch (race) {
                case FELINE, FAE, ELF -> s.square;
                default -> "coarse_dirt*2,gravel*2,dirt_path*2,cobblestone";
            };
        } else if (design.wealth() == 2 && s.path.contains("dirt_path*4")) s.path = "gravel*2,cobblestone*2,dirt_path*2,andesite";
        return s;
    }

    /** the trees and flowers of the land; and what the ground is made of */
    private void wild(Race race, Design design, net.minecraft.util.RandomSource dice) {
        boolean own = race == Race.FAE || race == Race.REVENANT || race == Race.TIEFLING || race == Race.DRAGONBORN && dice.nextBoolean() || race == Race.STONEKIN || race == Race.ELF && dice.nextInt(3) > 0;
        if (!own) switch (design.soil()) {
            case COLD, SNOW -> this.tree("spruce", "spruce_leaves");
            case HIGH -> this.tree(dice.nextBoolean() ? "spruce" : "birch", null);
            case DRY -> this.tree("jungle", "jungle_leaves");
            case WARM -> this.tree(dice.nextBoolean() ? "acacia" : "jungle", null);
            case RED -> this.tree(dice.nextBoolean() ? "oak" : "acacia", null);
            case WET -> this.tree(dice.nextBoolean() ? "mangrove" : "oak", null);
            default -> {
                switch (dice.nextInt(5)) {
                    case 0 -> this.tree("birch", null);
                    case 1 -> this.tree("dark_oak", null);
                    case 2 -> this.tree("poplar", "red_poplar_leaves");
                    default -> this.tree("oak", null);
                }
            }
        }
        if (race != Race.FELINE && design.soil() == Design.Soil.DRY) {
            this.turf = "sand";
            this.soil = "sandstone";
            this.rock = "sandstone";
            this.path = this.path.replace("dirt_path", "smooth_sandstone").replace("coarse_dirt", "sand").replace("podzol", "sand").replace("moss_block", "sand").replace("rooted_dirt", "sandstone");
            this.flowers = List.of("dead_bush", "short_dry_grass", "dead_bush");
        }
        if (race != Race.FELINE && design.soil() == Design.Soil.RED) {
            this.turf = "red_sand";
            this.soil = "terracotta";
            this.rock = "terracotta";
            this.path = this.path.replace("dirt_path", "smooth_red_sandstone").replace("moss_block", "red_sand").replace("podzol", "red_sand");
            this.flowers = List.of("dead_bush", "short_dry_grass", "dead_bush");
        }
        if (race == Race.FELINE && design.soil() != Design.Soil.DRY && design.soil() != Design.Soil.RED) {
            this.turf = "grass_block";
            this.soil = "dirt";
            this.rock = "stone";
            this.path = "smooth_sandstone*2,dirt_path*2,sandstone,gravel";
            this.flowers = List.of("orange_tulip", "allium", "dandelion", "poppy");
        }
        if (race == Race.FELINE && design.soil() == Design.Soil.RED) {
            this.turf = "red_sand";
            this.soil = "red_sandstone";
            this.rock = "terracotta";
        }
    }

    private void tree(String wood, String leaves) {
        this.trunk = wood + "_log";
        this.leaf = leaves != null ? leaves : wood + "_leaves";
        this.bush = this.leaf + (this.turf.equals("grass_block") ? "*3,flowering_azalea_leaves" : "");
    }

    private Style roof(String... of) {
        this.roof = of[0];
        this.roofs = List.of(of);
        return this;
    }

    private Style plaster(String... of) {
        this.upper = of[0];
        this.uppers = List.of(of);
        return this;
    }

    private Style stone(String foot, String wall, String trim, String step, String rail) {
        this.foot = foot;
        this.wall = wall;
        this.trim = trim;
        this.step = step;
        this.rail = rail;
        return this;
    }

    private void human(Design d, net.minecraft.util.RandomSource dice) {
        switch (d.soil()) {
            case COLD -> {
                this.woods(dice.nextBoolean() ? "spruce" : "pale_oak", "dark_oak");
                this.frame = "stripped_spruce_log";
                this.plaster("calcite*3,diorite", "spruce_planks", "light_gray_terracotta*2,white_terracotta", "stripped_spruce_wood");
                this.roof("dark_oak_planks", "deepslate_tiles", "spruce_planks");
                this.rake = "spruce_planks";
            }
            case SNOW -> {
                this.woods("spruce", "spruce");
                this.stone("stone*2,cobblestone,andesite", "stone_bricks*2,stone,andesite", "polished_andesite", "stone_brick", "stone_brick_wall");
                this.frame = "spruce_log";
                this.plaster("spruce_planks", "stripped_spruce_wood", "white_terracotta*2,calcite", "blue_terracotta,cyan_terracotta");
                this.roof("deepslate_tiles", "dark_oak_planks", "blue_concrete");
                this.rake = "spruce_planks";
                this.pitch = dice.nextInt(3) > 0 ? 2 : 1;
                this.beds = List.of("light_blue", "white", "red");
            }
            case DRY -> {
                this.woods("acacia", "jungle");
                this.stone("sandstone*2,cut_sandstone,smooth_sandstone", "smooth_sandstone*2,sandstone,mud_bricks", "cut_sandstone", "sandstone", "sandstone_wall");
                this.frame = dice.nextBoolean() ? "stripped_acacia_log" : "stripped_jungle_log";
                this.plaster("white_terracotta*2,smooth_sandstone", "mud_bricks*2,packed_mud", "yellow_terracotta,white_terracotta", "calcite*2,smooth_sandstone");
                this.roof("granite", "bricks", "acacia_planks");
                this.rake = "smooth_sandstone";
                this.pitch = 0.5;
                this.square = "smooth_sandstone*3,cut_sandstone,polished_granite";
            }
            case WARM -> {
                this.woods(dice.nextBoolean() ? "jungle" : "acacia", "mangrove");
                this.stone("mud_bricks*2,packed_mud,granite", "mud_bricks*3,packed_mud,terracotta", "polished_granite", "mud_brick", "mud_brick_wall");
                this.frame = "stripped_mangrove_log";
                this.plaster("white_terracotta*2,calcite", "orange_terracotta*2,terracotta", "yellow_terracotta*2,white_terracotta", "bamboo_planks");
                this.roof("bamboo_mosaic", "mangrove_planks", "bricks");
                this.rake = "mangrove_planks";
                this.square = "mud_bricks*2,packed_mud,polished_granite,terracotta";
            }
            case WET -> {
                this.woods(dice.nextBoolean() ? "mangrove" : "oak", "dark_oak");
                this.stone("mossy_cobblestone*2,cobblestone,mud_bricks", "mud_bricks*2,packed_mud,mossy_cobblestone", "packed_mud", "mud_brick", "mossy_cobblestone_wall");
                this.frame = "mangrove_log";
                this.plaster("packed_mud*2,mud_bricks", "white_terracotta,green_terracotta,white_terracotta", "stripped_mangrove_wood", "brown_terracotta*2,packed_mud");
                this.roof("bamboo_mosaic", "spruce_planks", "mossy_cobblestone");
                this.square = "mossy_cobblestone*2,mud_bricks,cobblestone,gravel";
                this.rake = "dark_oak_planks";
            }
            case HIGH -> {
                this.woods("spruce", "dark_oak");
                this.stone("stone*2,cobblestone,mossy_cobblestone", dice.nextBoolean() ? "stone*2,andesite*2,cobblestone" : "granite*2,cobblestone,stone,polished_granite", "polished_andesite", "stone_brick", "cobblestone_wall");
                this.frame = "stripped_dark_oak_log";
                this.plaster("stone*2,andesite", "calcite*3,diorite", "cobblestone*2,stone", "spruce_planks");
                this.roof("deepslate_tiles", "tuff_bricks", "spruce_planks");
                this.rake = "spruce_planks";
            }
            case RED -> {
                this.woods("acacia", "mangrove");
                this.stone("red_sandstone*2,cut_red_sandstone,terracotta", "smooth_red_sandstone*2,red_sandstone,terracotta", "cut_red_sandstone", "red_sandstone", "red_sandstone_wall");
                this.frame = "stripped_mangrove_log";
                this.plaster("white_terracotta*2,yellow_terracotta", "orange_terracotta*2,terracotta", "red_terracotta,brown_terracotta", "smooth_red_sandstone*2,terracotta");
                this.roof("bricks", "granite", "mangrove_planks");
                this.rake = "dark_oak_planks";
                this.square = "smooth_red_sandstone*2,cut_red_sandstone,terracotta";
            }
            default -> {
                switch (dice.nextInt(6)) {
                    case 0 -> {   // a town of bricks
                        this.stone("stone_bricks*2,cobblestone", "bricks*4,granite", "polished_andesite", "stone_brick", "brick_wall");
                        this.frame = null;
                        this.plaster("bricks*4,granite", "bricks", "calcite*3,white_terracotta");
                        this.roof("deepslate_tiles", "dark_oak_planks");
                        this.rake = "dark_oak_planks";
                        this.woods("oak", "dark_oak");
                    }
                    case 1 -> {   // whitewash under thatch
                        this.plaster("calcite*3,white_terracotta", "white_terracotta", "yellow_terracotta,white_terracotta*2");
                        this.roof("bamboo_mosaic", "bamboo_mosaic", "spruce_planks");
                        this.rake = "oak_planks";
                        this.frame = "stripped_dark_oak_log";
                    }
                    case 2 -> {   // colours of the hills
                        this.plaster("yellow_terracotta*2,sandstone", "pink_terracotta*2,white_terracotta", "light_blue_terracotta,white_terracotta*2", "lime_terracotta,white_terracotta*2");
                        this.roof("bricks", "granite");
                        this.rake = "spruce_planks";
                    }
                    case 3 -> {   // poplar and stone
                        this.woods("poplar", "dark_oak");
                        this.frame = "stripped_poplar_log";
                        this.plaster("diorite*2,calcite", "poplar_planks", "light_gray_terracotta");
                        this.roof("tuff_bricks", "deepslate_tiles");
                    }
                    default -> {
                    }
                }
            }
        }
    }

    private void elf(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(4)) {
            case 0 -> {   // gold of the autumn
                this.woods("poplar", "birch");
                this.frame = "stripped_birch_log";
                this.upper = "poplar_planks";
                this.roof("waxed_oxidized_cut_copper", "poplar_planks");
                this.rake = "birch_planks";
                this.banner = "yellow";
            }
            case 1 -> {   // white and rose
                this.woods("pale_oak", "cherry");
                this.frame = "stripped_cherry_log";
                this.upper = "calcite*3,polished_calcite";
                this.roof("cherry_planks", "pink_concrete");
                this.rake = "pale_oak_planks";
                this.trunk = "cherry_log";
                this.leaf = "cherry_leaves";
                this.bush = "cherry_leaves*2,flowering_azalea_leaves";
                this.banner = "pink";
            }
            case 2 -> {   // stone that has been here longer than anybody
                this.stone("mossy_stone_bricks*2,stone_bricks", "polished_diorite*2,diorite,calcite", "polished_diorite", "mossy_stone_brick", "mossy_stone_brick_wall");
                this.roof("waxed_weathered_cut_copper", "waxed_oxidized_cut_copper");
                this.square = "mossy_stone_bricks*2,moss_block,polished_diorite";
            }
            default -> {
            }
        }
        if (d.soil() == Design.Soil.SNOW) {
            this.roof("light_blue_concrete", "white_concrete", "cyan_concrete");
            this.square = "snow_bricks*2,polished_diorite,packed_ice_bricks";
            this.path = "gravel*2,polished_diorite,snow_block";
        }
    }

    private void dwarf(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(4)) {
            case 0 -> {   // granite and copper
                this.stone("granite*2,polished_granite,cobblestone", "polished_granite*2,granite,bricks", "polished_granite", "granite", "granite_wall");
                this.upper = "granite*2,polished_granite";
                this.frame = "stripped_dark_oak_log";
                this.roof("waxed_exposed_cut_copper", "waxed_cut_copper");
                this.rake = "dark_oak_planks";
                this.square = "polished_granite*2,granite,polished_andesite";
            }
            case 1 -> {   // tuff and dark wood
                this.stone("tuff_bricks*2,polished_tuff", "tuff_bricks*3,polished_tuff,tuff", "polished_tuff", "tuff_brick", "tuff_brick_wall");
                this.upper = "spruce_planks*2,stripped_spruce_wood";
                this.frame = "dark_oak_log";
                this.roof("deepslate_tiles", "dark_oak_planks");
                this.square = "polished_tuff*2,tuff_bricks,stone_bricks";
            }
            default -> {
            }
        }
        if (d.soil() == Design.Soil.SNOW) this.roof("deepslate_tiles", "blue_concrete");
    }

    private void orc(Design d, net.minecraft.util.RandomSource dice) {
        if (d.soil() == Design.Soil.SNOW || d.soil() == Design.Soil.COLD) {
            this.roof("white_wool", "gray_wool");
            this.upper = "gray_wool*2,brown_wool";
            this.beds = List.of("white", "gray");
        } else if (d.soil() == Design.Soil.DRY || d.soil() == Design.Soil.RED || d.soil() == Design.Soil.WARM) {
            this.woods("acacia", "mangrove");
            this.wall = "stripped_acacia_wood*2,acacia_planks";
            this.frame = "acacia_log";
            this.roof("orange_wool", "red_wool", "brown_wool");
            this.rake = "acacia_planks";
        } else if (dice.nextBoolean()) this.roof("brown_wool", "gray_wool", "black_wool");
    }

    private void feline(Design d, net.minecraft.util.RandomSource dice) {
        switch (d.soil() == Design.Soil.RED ? 0 : 1 + dice.nextInt(3)) {
            case 0 -> {
                this.stone("red_sandstone*2,cut_red_sandstone", "smooth_red_sandstone*3,red_sandstone,orange_terracotta", "cut_red_sandstone", "red_sandstone", "red_sandstone_wall");
                this.plaster("orange_terracotta*2,smooth_red_sandstone*2", "white_terracotta", "yellow_terracotta*2,orange_terracotta");
                this.rake = "smooth_red_sandstone";
                this.floor = "smooth_red_sandstone";
                this.square = "smooth_red_sandstone*3,cut_red_sandstone,terracotta";
            }
            case 1 -> this.plaster("white_terracotta*3,calcite", "light_blue_terracotta,white_terracotta*2", "white_concrete");   // white by the sea
            case 2 -> {   // mud, with beams that stick out
                this.wall = "mud_bricks*3,packed_mud";
                this.plaster("packed_mud*3,mud_bricks", "mud_bricks*2,packed_mud", "terracotta*2,packed_mud");
                this.rake = "mud_bricks";
                this.trim = "packed_mud";
            }
            default -> this.plaster("white_terracotta*2,smooth_sandstone*2,orange_terracotta", "yellow_terracotta*2,smooth_sandstone", "pink_terracotta*2,white_terracotta");
        }
    }

    private void lycan(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(3)) {
            case 0 -> {
                this.woods("dark_oak", "spruce");
                this.wall = "dark_oak_log[axis=x]*2,stripped_dark_oak_log[axis=x]";
                this.upper = "dark_oak_planks*2,spruce_planks";
                this.frame = "spruce_log";
                this.roof("deepslate_tiles", "dark_oak_planks");
                this.rake = "spruce_planks";
            }
            case 1 -> {
                this.wall = "cobblestone*2,mossy_cobblestone,stone";
                this.roof("mossy_cobblestone", "spruce_planks");
            }
            default -> {
            }
        }
        if (d.soil() == Design.Soil.SNOW) this.pitch = 2;
    }

    private void tiefling(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(3)) {
            case 0 -> {
                this.woods("dark_oak", "crimson");
                this.uppers = List.of("red_terracotta,brown_terracotta", "red_nether_bricks*2,nether_bricks", "gray_terracotta");
                this.roof("red_concrete", "deepslate_tiles", "nether_bricks");
                this.beds = List.of("red", "black", "orange");
                this.banner = "red";
            }
            case 1 -> {
                this.woods("warped", "dark_oak");
                this.shade = "warped";
                this.uppers = List.of("cyan_terracotta,gray_terracotta", "deepslate_bricks", "blue_terracotta*2,black_terracotta");
                this.roof("blue_concrete", "purple_concrete", "warped_planks");
                this.floor = "warped_planks";
                this.glass = "purple_stained_glass_pane";
            }
            default -> {
            }
        }
    }

    private void dragonborn(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(3)) {
            case 0 -> {   // white walls, black beams and blue tiles
                this.woods("dark_oak", "dark_oak");
                this.upper = "calcite*3,white_terracotta";
                this.frame = "dark_oak_log";
                this.roof("cyan_concrete", "blue_concrete");
                this.rake = "dark_oak_planks";
                this.trim = "polished_deepslate";
                this.banner = "blue";
            }
            case 1 -> {   // sulphur and basalt
                this.upper = "sulfur_bricks*2,polished_sulfur";
                this.frame = "polished_basalt";
                this.roof("deepslate_tiles", "polished_blackstone_bricks");
                this.rake = "polished_blackstone";
                this.banner = "yellow";
            }
            default -> {
            }
        }
    }

    private void revenant(Design d, net.minecraft.util.RandomSource dice) {
        if (dice.nextInt(3) == 0) {
            this.woods("dark_oak", "pale_oak");
            this.frame = "stripped_pale_oak_log";
            this.uppers = List.of("light_gray_terracotta*2,andesite", "gray_terracotta,tuff", "cobbled_deepslate,deepslate_bricks");
            this.roof("dark_oak_planks", "cobbled_deepslate");
        }
    }

    private void stonekin(Design d, net.minecraft.util.RandomSource dice) {
        switch (dice.nextInt(3)) {
            case 0 -> {
                this.stone("granite*2,stone,mossy_cobblestone", "granite*3,stone,polished_granite", "polished_granite", "granite", "granite_wall");
                this.upper = "granite*2,terracotta";
                this.roof("mossy_cobblestone", "granite");
                this.rake = "polished_granite";
                this.square = "polished_granite*2,moss_block,granite";
            }
            case 1 -> {
                this.stone("smooth_basalt*2,calcite,tuff", "calcite*2,diorite*2,smooth_basalt", "polished_diorite", "diorite", "diorite_wall");
                this.upper = "diorite*2,calcite";
                this.roof("diorite", "polished_diorite");
                this.rake = "polished_diorite";
            }
            default -> {
            }
        }
    }

    private void city(boolean dark, Design d, net.minecraft.util.RandomSource dice) {
        if (dark) switch (dice.nextInt(3)) {
            case 0 -> {
                this.upper = "red_terracotta,brown_terracotta,black_terracotta";
                this.roof("deepslate_tiles", "nether_bricks");
                this.uppers = List.of("gray_terracotta*2,black_terracotta", "red_nether_bricks*2,nether_bricks", "deepslate_bricks");
            }
            case 1 -> {
                this.uppers = List.of("cobbled_deepslate,deepslate_bricks", "purple_terracotta,black_terracotta", "gray_terracotta*2,black_terracotta");
                this.roof("deepslate_tiles", "purple_concrete", "black_concrete");
            }
            default -> this.uppers = List.of("gray_terracotta*2,black_terracotta", "deepslate_bricks", "black_terracotta");
        }
        else switch (dice.nextInt(4)) {
            case 0 -> {
                this.uppers = List.of("white_terracotta*3,calcite", "yellow_terracotta*2,smooth_sandstone", "light_blue_terracotta,white_terracotta*2", "pink_terracotta,white_terracotta*2");
                this.roof("bricks", "granite");
            }
            case 1 -> {   // slate and grey stone
                this.woods("oak", "dark_oak");
                this.uppers = List.of("stone_bricks*3,andesite", "calcite*3,diorite", "light_gray_terracotta*2,white_terracotta");
                this.roof("deepslate_tiles", "tuff_bricks");
                this.rake = "dark_oak_planks";
            }
            case 2 -> {
                this.uppers = List.of("bricks", "calcite*3,white_terracotta", "granite*2,polished_granite");
                this.roof("waxed_oxidized_cut_copper", "bricks", "deepslate_tiles");
            }
            default -> this.uppers = List.of("calcite*3,white_terracotta", "smooth_sandstone*3,sandstone", "white_terracotta");
        }
    }
}
