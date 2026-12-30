package dragonrealms.map;

import java.util.HashMap;
import java.util.Map;

/** What the land is like, as far as somebody who draws maps cares. The order is what is sent and must only grow at the end. */
public enum Ground {
    UNKNOWN(0xE2CFA0), DEEP(0x4F7F99, "deep_ocean", "deep_lukewarm_ocean", "deep_cold_ocean"), SEA(0x6C9BAE, "ocean", "cold_ocean"), WARM(0x6FB0B0, "warm_ocean", "lukewarm_ocean"), ICE(0xA9C6CE, "frozen_ocean", "deep_frozen_ocean"),
    RIVER(0x6C9BAE, "river"), ICY_RIVER(0xA9C6CE, "frozen_river"),
    BEACH(0xEBD79C, "beach"), SHORE(0xB4A88E, "stony_shore"),
    PLAINS(0xBFC07A, "plains", "sunflower_plains"), MEADOW(0xA9C07C, "meadow", "flower_forest"), CHERRY(0xE0A8B0, "cherry_grove"),
    FOREST(0x90A860, "forest", "dappled_forest"), BIRCH(0xA8B468, "birch_forest", "old_growth_birch_forest"), DARK(0x66804A, "dark_forest"), PALE(0xB4B4A4, "pale_garden"),
    TAIGA(0x7E9A70, "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga"), SNOW(0xEDEBE2, "snowy_plains", "snowy_beach"), SNOWY_TAIGA(0xD3DAD2, "snowy_taiga", "grove"), SPIKES(0xCBE0E6, "ice_spikes"),
    JUNGLE(0x6E9A3E, "jungle", "sparse_jungle", "bamboo_jungle"), SAVANNA(0xC6B25C, "savanna", "savanna_plateau", "windswept_savanna"), DESERT(0xEACB80, "desert"), BADLANDS(0xD08850, "badlands", "eroded_badlands", "wooded_badlands"),
    SWAMP(0x7E8850, "swamp"), MANGROVE(0x74844A, "mangrove_swamp"), HILLS(0xA8AC84, "windswept_hills", "windswept_gravelly_hills", "windswept_forest"), STONY(0xB0A48E, "stony_peaks"), PEAKS(0xE6E6E0, "snowy_slopes", "frozen_peaks", "jagged_peaks"),
    MUSHROOM(0xB08CA0, "mushroom_fields"),
    WASTES(0x9A4038, "nether_wastes"), CRIMSON(0xB03030, "crimson_forest"), WARPED(0x3E9088, "warped_forest"), SOUL(0x7A6454, "soul_sand_valley"), BASALT(0x6A666A, "basalt_deltas"),
    END(0xD8D49C, "end_highlands", "end_midlands", "the_end"), ISLES(0xCFCBA0, "end_barrens", "small_end_islands"),
    // the Echo, below everything (module deep)
    LAMPS(0x5E9C94, "lamp_gardens"), OSSUARY(0xB4A888, "titan_ossuary"), SILENT(0x4A6E8C, "silent_sea"), HANGING(0x6C7890, "hanging_quarter"), CRYSTALS(0xC09CC0, "crystal_desert"),
    // the Aether, behind the doors of snow (module aether)
    SKY_WASTES(0xDCE4EE, "aether_wastes"), DAWN(0xE8B8A8, "dawn_forest"), DUSK(0x8C88C4, "dusk_forest"), ANIMAS(0xC0C8B4, "anima_valley"), COLUMNS(0xA4CCEA, "ice_deltas");

    private static final Ground[] ALL = values();
    private static final Map<String, Ground> BY_NAME = new HashMap<>();

    static {
        for (Ground g : ALL) for (String name : g.biomes) BY_NAME.put(name, g);
    }

    /** what the paper is washed with */
    public final int color;
    private final String[] biomes;

    Ground(int color, String... biomes) {
        this.color = color;
        this.biomes = biomes;
    }

    public boolean water() {
        return this.ordinal() >= DEEP.ordinal() && this.ordinal() <= ICY_RIVER.ordinal() || this == SILENT;
    }

    public boolean river() {
        return this == RIVER || this == ICY_RIVER;
    }

    public static Ground of(int id) {
        return id < 0 || id >= ALL.length ? UNKNOWN : ALL[id];
    }

    /** By the name of a biome; lands of other mods by what their name sounds like. */
    public static Ground of(String biome) {
        Ground known = BY_NAME.get(biome);
        if (known != null) return known;
        if (biome.contains("ocean") || biome.contains("sea") || biome.contains("lake")) return SEA;
        if (biome.contains("river")) return RIVER;
        if (biome.contains("beach") || biome.contains("shore")) return BEACH;
        if (biome.contains("snow") || biome.contains("ice") || biome.contains("frozen")) return SNOW;
        if (biome.contains("jungle")) return JUNGLE;
        if (biome.contains("swamp") || biome.contains("marsh")) return SWAMP;
        if (biome.contains("desert") || biome.contains("dune")) return DESERT;
        if (biome.contains("peak") || biome.contains("mountain")) return STONY;
        if (biome.contains("hill")) return HILLS;
        if (biome.contains("taiga") || biome.contains("pine")) return TAIGA;
        if (biome.contains("forest") || biome.contains("wood")) return FOREST;
        return PLAINS;
    }
}
