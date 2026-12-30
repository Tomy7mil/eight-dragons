package dragonrealms.bond;

import dragonrealms.saga.Craft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What can be fetched from an expedition, and how long it takes: only what lies, stands or runs about in the world. Known on both sides, so that the screen and the server always say the same.
 *
 * <p>All numbers are for one common worker of level 20 with a tool of iron, and about a third or a quarter of what a player gets who does nothing else: whoever wants it quickly fetches it alone.
 */
public final class Harvest {
    public enum Group {
        WOOD, STONE, ORE, FIELD, GAME, SEA, NETHER, AETHER;

        public MutableComponent title() {
            return Component.translatable("trip.dragon_realms.group." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    /** What it takes in the hand. */
    public enum Tool {
        NONE, AXE, PICKAXE, SHOVEL, HOE, BLADE, ROD
    }

    /**
     * @param rate    how many in a minute
     * @param way     minutes to get there and back
     * @param vein    how many there are nearby before one has to look further and further: the next time takes longer, until some days have gone by
     * @param risk    0 none, 1 little, 2 some, 3 much
     * @param amounts what can be asked for
     */
    public record Good(String id, Item item, Group group, Craft craft, Tool tool, double rate, double way, int vein, int risk, int[] amounts) {
        /** Something that costs an effort to get even with good tools. */
        public boolean precious() {
            return this.rate < 1;
        }
    }

    /** One of those who go, as far as it matters for the time. @param tool from 0 for bare hands to 6; armour: points of it */
    public record Worker(long soul, int level, int skill, float knack, int tool, int armour) {
    }

    private static final int[] MANY = {16, 32, 64, 128, 256}, SOME = {8, 16, 32, 64, 128}, FEW = {4, 8, 16, 32}, LITTLE = {2, 4, 8, 16};
    /** nobody stays away longer than this, in minutes */
    public static final double MOST = 60;
    /** nobody is back sooner */
    public static final double LEAST = 3;

    private static final Map<String, Good> ALL = new LinkedHashMap<>();

    static {
        for (String wood : "oak birch spruce jungle acacia dark_oak mangrove cherry pale_oak".split(" ")) add(Group.WOOD, wood + "_log", Craft.WOOD, Tool.AXE, 8, 2, 384, 0, MANY);
        for (String s : "cobblestone:14 cobbled_deepslate:10 stone:0 andesite:12 diorite:12 granite:12 tuff:12 calcite:7 blackstone:0".split(" ")) stone(s, Tool.PICKAXE, Craft.MINING);
        for (String s : "dirt:20 sand:18 red_sand:16 gravel:16 clay_ball:14 snow_block:12 ice:0 terracotta:8 moss_block:5".split(" ")) stone(s, Tool.SHOVEL, Craft.MINING);
        add(Group.STONE, "flint", Craft.MINING, Tool.SHOVEL, 3, 2, 96, 0, SOME);
        add(Group.STONE, "obsidian", Craft.MINING, Tool.PICKAXE, 0.8, 4, 48, 2, FEW);
        add(Group.ORE, "coal", Craft.MINING, Tool.PICKAXE, 5, 3, 192, 1, MANY);
        add(Group.ORE, "raw_copper", Craft.MINING, Tool.PICKAXE, 5, 3, 192, 1, MANY);
        add(Group.ORE, "raw_iron", Craft.MINING, Tool.PICKAXE, 2.2, 3, 96, 1, SOME);
        add(Group.ORE, "raw_gold", Craft.MINING, Tool.PICKAXE, 0.8, 3, 40, 2, FEW);
        add(Group.ORE, "iceandfire:raw_silver", Craft.MINING, Tool.PICKAXE, 0.9, 3, 40, 1, FEW);
        add(Group.ORE, "redstone", Craft.MINING, Tool.PICKAXE, 5, 3, 160, 2, SOME);
        add(Group.ORE, "lapis_lazuli", Craft.MINING, Tool.PICKAXE, 3, 3, 96, 2, SOME);
        add(Group.ORE, "amethyst_shard", Craft.MINING, Tool.PICKAXE, 1.5, 3, 48, 1, FEW);
        add(Group.ORE, "diamond", Craft.MINING, Tool.PICKAXE, 0.22, 3, 16, 2, LITTLE);
        add(Group.ORE, "emerald", Craft.MINING, Tool.PICKAXE, 0.2, 4, 16, 2, LITTLE);
        add(Group.ORE, "iceandfire:sapphire_gem", Craft.MINING, Tool.PICKAXE, 0.18, 4, 12, 2, LITTLE);
        field("wheat:7 carrot:6 potato:6 beetroot:6 wheat_seeds:9 melon_slice:10 sugar_cane:8 sweet_berries:7 bamboo:12 cactus:5", 256, MANY);
        field("pumpkin:3 apple:1.5 brown_mushroom:3 red_mushroom:3 cocoa_beans:3 glow_berries:3 honeycomb:1.2 dandelion:6 poppy:6", 96, SOME);
        for (String s : "beef:4 porkchop:4 mutton:4 chicken:4 white_wool:4 egg:3 feather:3".split(" ")) game(s, 1, 128, SOME);
        game("leather:1.6", 1, 64, SOME);
        game("rabbit_hide:0.9", 0, 32, FEW);
        for (String s : "string:2.5 bone:3 gunpowder:1.2".split(" ")) game(s, 2, 64, SOME);
        game("slime_ball:0.8", 2, 32, FEW);
        for (String s : "cod:3 salmon:2.5".split(" ")) sea(s, Tool.ROD, 128, SOME);
        for (String s : "tropical_fish:0.6 pufferfish:0.5".split(" ")) sea(s, Tool.ROD, 24, FEW);
        sea("kelp:9", Tool.NONE, 256, MANY);
        for (String s : "ink_sac:2 sea_pickle:1.5 glow_ink_sac:0.8".split(" ")) sea(s, Tool.NONE, 48, SOME);
        other(Group.NETHER, "netherrack:20 blackstone:10 basalt:10 soul_sand:8 soul_soil:8 magma_block:4", Tool.PICKAXE, Craft.MINING, 384, MANY);
        other(Group.NETHER, "quartz:4 glowstone_dust:5 gold_nugget:8", Tool.PICKAXE, Craft.MINING, 160, SOME);
        other(Group.NETHER, "crimson_stem:7 warped_stem:7", Tool.AXE, Craft.WOOD, 256, MANY);
        other(Group.NETHER, "nether_wart:1.5", Tool.NONE, Craft.LAND, 48, SOME);
        String a = "dragon_aether:";
        other(Group.AETHER, a + "aetherrack:20 " + a + "whitestone:10 " + a + "anima_sand:8 " + a + "anima_soil:8", Tool.PICKAXE, Craft.MINING, 384, MANY);
        other(Group.AETHER, a + "sky_basalt:4 " + a + "starstone_dust:5 iceandfire:silver_nugget:8", Tool.PICKAXE, Craft.MINING, 160, SOME);
        other(Group.AETHER, a + "dawn_stem:7 " + a + "dusk_stem:7", Tool.AXE, Craft.WOOD, 256, MANY);
        other(Group.AETHER, a + "frost_wart:1.5", Tool.NONE, Craft.LAND, 48, SOME);
    }

    private Harvest() {
    }

    // ---- the list

    private static void add(Group group, String id, Craft craft, Tool tool, double rate, double way, int vein, int risk, int[] amounts) {
        Identifier name = Identifier.parse(id);
        // what a mod brings that is not there is not offered
        BuiltInRegistries.ITEM.getOptional(name).ifPresent(item -> ALL.put(name.toString(), new Good(name.toString(), item, group, craft, tool, rate, way, vein, risk, amounts)));
    }

    /** @param of the name and how many in a minute, 0 for what is not offered */
    private static void one(Group group, String of, Craft craft, Tool tool, double way, int vein, int risk, int[] amounts) {
        int at = of.lastIndexOf(':');
        double rate = Double.parseDouble(of.substring(at + 1));
        if (rate > 0) add(group, of.substring(0, at), craft, tool, rate, way, vein, risk, amounts);
    }

    private static void stone(String of, Tool tool, Craft craft) {
        one(Group.STONE, of, craft, tool, 2, 512, 0, MANY);
    }

    private static void field(String all, int vein, int[] amounts) {
        for (String s : all.split(" ")) one(Group.FIELD, s, Craft.LAND, Tool.HOE, 2, vein, 0, amounts);
    }

    private static void game(String of, int risk, int vein, int[] amounts) {
        one(Group.GAME, of, Craft.LAND, Tool.BLADE, 2.5, vein, risk, amounts);
    }

    private static void sea(String of, Tool tool, int vein, int[] amounts) {
        one(Group.SEA, of, Craft.LAND, tool, 3, vein, 0, amounts);
    }

    private static void other(Group group, String all, Tool tool, Craft craft, int vein, int[] amounts) {
        for (String s : all.split(" ")) one(group, s, craft, tool, 4, vein, 3, amounts);
    }

    public static List<Good> all() {
        return new ArrayList<>(ALL.values());
    }

    @Nullable
    public static Good of(String id) {
        return ALL.get(id);
    }

    public static boolean allows(Good good, int much) {
        for (int n : good.amounts) if (n == much) return true;
        return false;
    }

    // ---- how long

    /** What one of them gets done beside a common worker, who is 1. */
    public static double speed(Good good, Worker w) {
        double level = w.level < 20 ? 0.55 + 0.45 * w.level / 20 : 1 + 0.5 * (w.level - 20) / 40;
        double craft = 1 + 0.5 * Math.min(1, w.skill / 30.0) + w.knack;
        double tool = good.tool == Tool.NONE ? 1 : new double[]{0.6, 0.7, 0.8, 1, 1.2, 1.35, 1.45}[Math.clamp(w.tool, 0, 6)];
        return level * craft * tool;
    }

    /** What several of them get done: they stand in each other's way a little. */
    public static double speed(Good good, List<Worker> all) {
        double sum = 0;
        for (Worker w : all) sum += speed(good, w);
        return sum * (1 - 0.05 * Math.min(4, Math.max(0, all.size() - 1)));
    }

    /**
     * Minutes until they are back.
     *
     * @param tired how much further they have to look than the first time: 0 for not at all
     * @param fed   whether there is enough to eat in their packs
     */
    public static double minutes(Good good, int much, List<Worker> all, float tired, boolean fed) {
        if (all.isEmpty()) return 0;
        return Math.max(LEAST, good.way + much / (good.rate * speed(good, all)) * (1 + tired) * (fed ? 1 : 1.15));
    }

    /** Things to eat that each of them takes along. */
    public static int food(double minutes) {
        return (int) Math.ceil(minutes / 6);
    }

    /** How likely it is that something happens to them on the way: never death, never the loss of what they wear. */
    public static float risk(Good good, List<Worker> all) {
        if (good.risk == 0 || all.isEmpty()) return 0;
        double level = 0, armour = 0;
        for (Worker w : all) {
            level += w.level;
            armour += w.armour;
        }
        level /= all.size();
        armour /= all.size();
        double p = new double[]{0, 0.14, 0.34, 0.55}[good.risk] * Math.clamp(1.3 - level / 45, 0.35, 1.3) * Math.clamp(1.15 - armour / 40, 0.6, 1.15) / Math.sqrt(all.size());
        return (float) Math.clamp(p, 0.02, 0.75);
    }

    /** In words: 0 calm, 1 a little, 2 some, 3 much. */
    public static int danger(float risk) {
        return risk <= 0 ? 0 : risk < 0.1F ? 1 : risk < 0.28F ? 2 : 3;
    }
}
