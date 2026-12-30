package dragonrealms.people;

import dragonrealms.DragonRealms;
import dragonrealms.realm.Job;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.VegetationBlock;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What kind of thing something is, for those who buy. Nobody has a list: whoever works with metal takes everything of metal, also what another part of the pack brings along some day. It goes by the
 * tags that all mods share, by what the thing can do and, where that says nothing, by its name.
 */
public enum Goods {
    METAL, ORE, GEM, STONE, WOOD, BUILD, TOOL, ARMS, SHOT, ARMOUR, FOOD, FISH, CROP, SEED,
    /** what animals give: wool, leather, milk, eggs, honey */
    HERD,
    /** what is left of beasts and monsters: hides, bones, teeth */
    PREY,
    /** what beasts need, or are */
    BEAST,
    MAGIC, POTION, PAPER, HOLY, CLOTH, WIRE, HOME,
    /** light, ropes and ladders: what one needs under the ground and out in the open */
    CAMP,
    ROAD, MUSIC,
    /** nothing else fits: only for those who buy a bit of everything */
    ODD;

    /** Things that somebody would miss: gifts, letters, what is left of a great enemy. Nobody takes them, however much one offers them. */
    public static final TagKey<Item> KEEPSAKES = TagKey.create(Registries.ITEM, DragonRealms.id("keepsakes"));

    /** what each trade takes, the main thing first */
    private static final Map<Job, Set<Goods>> TRADES = new EnumMap<>(Job.class);
    /** to whom one is sent with it */
    private static final Map<Goods, Job> BEST = new EnumMap<>(Goods.class);

    private static void trade(Job job, Goods... all) {
        TRADES.put(job, EnumSet.copyOf(List.of(all)));
    }

    static {
        trade(Job.FARMER, CROP, SEED, HERD, WOOD);
        trade(Job.COOK, FOOD, FISH, CROP, HERD, MUSIC);
        trade(Job.SMITH, METAL, TOOL, ARMS, ARMOUR, ORE, SHOT);
        trade(Job.MINER, ORE, GEM, METAL, STONE, WIRE, CAMP);
        trade(Job.MAGE, MAGIC, POTION, PAPER, GEM, WIRE);
        trade(Job.TAMER, BEAST, HERD, PREY, CROP);
        trade(Job.HUNTER, PREY, SHOT, FISH, HERD, ARMS, CAMP);
        trade(Job.PRIEST, HOLY, PAPER, POTION, CLOTH);
        // whoever rules builds: walls, roofs and what stands inside
        trade(Job.LORD, BUILD, STONE, WOOD, HOME);
        TRADES.put(Job.MERCHANT, EnumSet.allOf(Goods.class));
        for (Goods g : values()) BEST.put(g, switch (g) {
            case METAL, TOOL, ARMS, ARMOUR -> Job.SMITH;
            case ORE, GEM, WIRE, CAMP -> Job.MINER;
            case STONE, BUILD, HOME -> Job.LORD;
            case WOOD, CROP, SEED, HERD -> Job.FARMER;
            case FOOD, FISH -> Job.COOK;
            case PREY, SHOT -> Job.HUNTER;
            case BEAST -> Job.TAMER;
            case MAGIC, POTION, PAPER -> Job.MAGE;
            case HOLY, CLOTH -> Job.PRIEST;
            case ROAD, MUSIC, ODD -> Job.MERCHANT;
        });
    }

    /** Whether somebody of that trade takes one of these. */
    static boolean takes(Job job, Set<Goods> kinds) {
        for (Goods g : TRADES.getOrDefault(job, Set.of())) if (kinds.contains(g)) return true;
        return false;
    }

    static boolean trades(Job job) {
        return TRADES.containsKey(job);
    }

    /** Who would rather have this. */
    static Job best(Set<Goods> kinds) {
        return BEST.get(kinds.iterator().next());
    }

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    private static TagKey<Item> of(String space, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(space, path));
    }

    private static final TagKey<Item> INGOTS = common("ingots"), NUGGETS = common("nuggets"), RAW = common("raw_materials"), ORES = common("ores"), GEMS = common("gems"), DUSTS = common("dusts"), CROPS = common("crops"), SEEDS = common("seeds"), FOODS = common("foods"), FLOWERS = common("flowers"),
            MUSHROOMS = common("mushrooms"), TOOLS = common("tools"), MELEE = common("tools/melee_weapons"), MELEE_ONE = common("tools/melee_weapon"), RANGED = common("tools/ranged_weapon"), ARMOURS = common("armors"), DISCS = common("music_discs"), GLASS = common("glass_blocks"), PANES = common("glass_panes"),
            BUCKETS = common("buckets"), BONES = common("bones"), RODS = common("rods"), BLOODS = of("iceandfire", "dragon_bloods"), HEARTS = of("iceandfire", "dragon_hearts"), EGGS = of("iceandfire", "dragon_eggs"), DRAGON_ARMOUR = of("iceandfire", "dragon_armors"), SCALES = of("iceandfire", "scales/dragon"),
            SEA_SCALES = of("iceandfire", "scales/sea_serpent"), DRAGON_FOOD = of("iceandfire", "dragon_food_meat"), SKULLS = of("iceandfire", "dragon_skulls"), QUIVERS = of("spartan_weaponry_unofficial", "quivers"), PACKS = of("curios", "backpack"), UPGRADES = of("dragon_packs", "upgrades");
    /** where relics are worn */
    private static final List<TagKey<Item>> WORN = java.util.stream.Stream.of("ring", "necklace", "bracelet", "charm", "belt", "back", "head", "hands", "feet", "grimoire").map(s -> of("curios", s)).toList();

    private static final Set<String> WIRED = Set.of("redstone", "repeater", "comparator", "redstone_torch", "redstone_block", "piston", "sticky_piston", "observer", "hopper", "dispenser", "dropper", "crafter", "lever", "target", "daylight_detector", "tripwire_hook", "note_block", "redstone_lamp", "tnt",
            "sculk_sensor", "calibrated_sculk_sensor", "gunpowder", "slime_block", "honey_block"),
            HERDS = Set.of("leather", "feather", "egg", "blue_egg", "brown_egg", "milk_bucket", "honeycomb", "honey_bottle", "ink_sac", "glow_ink_sac", "turtle_scute", "armadillo_scute", "rabbit_hide"),
            PREYS = Set.of("string", "spider_eye", "fermented_spider_eye", "gunpowder", "slime_ball", "phantom_membrane", "rabbit_foot", "rotten_flesh", "bone", "magma_cream", "shulker_shell", "nautilus_shell", "prismarine_shard", "prismarine_crystals", "goat_horn", "cobweb"),
            SPELLS = Set.of("ender_pearl", "ender_eye", "blaze_rod", "blaze_powder", "breeze_rod", "ghast_tear", "magma_cream", "glowstone_dust", "nether_wart", "dragon_breath", "echo_shard", "experience_bottle", "end_crystal", "heart_of_the_sea", "fermented_spider_eye", "phantom_membrane", "glistering_melon_slice",
                    "totem_of_undying", "wind_charge", "fire_charge", "enchanting_table", "brewing_stand", "cauldron", "lectern", "enchanted_golden_apple", "golden_apple", "chorus_fruit", "popped_chorus_fruit", "conduit", "respawn_anchor", "recovery_compass", "glass_bottle", "ominous_bottle", "trial_key", "ominous_trial_key", "nether_star", "beacon"),
            SADDLERY = Set.of("saddle", "lead", "name_tag", "hay_block", "carrot_on_a_stick", "warped_fungus_on_a_stick", "wolf_armor", "bee_nest", "beehive"),
            SMITHY = Set.of("flint", "coal", "charcoal", "coal_block", "anvil", "chipped_anvil", "damaged_anvil", "smithing_table", "grindstone", "blast_furnace", "bell", "bucket", "iron_bars", "netherite_scrap", "ancient_debris", "smith_hammer", "lava_bucket"),
            ROADS = Set.of("compass", "clock", "spyglass", "map", "ender_chest", "dungeon_seeker", "elytra", "firework_rocket", "chest", "barrel", "treasure_map_1", "treasure_map_2", "dungeon_key", "dungeon_shard", "obol", "bundle"),
            CAMPS = Set.of("torch", "ladder", "scaffolding", "escape_rope", "campfire", "soul_campfire", "dynamite", "explosive_charge", "chain", "lead"),
            PAPERS = Set.of("paper", "book", "writable_book", "bookshelf", "enchanted_book", "arcane_ink", "blank_scroll", "manuscript", "bestiary", "feather", "map", "cartography_table", "chiseled_bookshelf"),
            HOLIES = Set.of("candle", "bell", "soul_lantern", "holy_water", "prayer_book", "black_grimoire", "book_of_songs", "rosary", "inverted_pendant", "old_talisman");

    /** Why nobody wants something, as the end of the name of a text; or null if it can be sold. */
    @Nullable
    static String unwanted(ItemStack stack) {
        Item item = stack.getItem();
        if (stack.is(KEEPSAKES) || stack.has(DataComponents.WRITTEN_BOOK_CONTENT) || stack.has(DataComponents.MAP_ID)) return "keepsake";
        // also what nobody can break off by themselves, such as the rock at the bottom of the world
        if (item instanceof SpawnEggItem || item instanceof GameMasterBlockItem || item instanceof BlockItem b && b.getBlock().defaultDestroyTime() < 0) return "nobody";
        if (stack.has(DataComponents.CREATIVE_SLOT_LOCK) || stack.has(DataComponents.INTANGIBLE_PROJECTILE)) return "nobody";
        if (full(stack)) return "full";
        // what is that rare has a story: nobody could pay for it, unless it lies in the shops themselves
        if (new ItemStack(item).getRarity() == Rarity.EPIC && !Prices.sold(item)) return "priceless";
        return null;
    }

    /** Whether there is something inside: whoever sells a bag does not want to sell what is in it. Bags, horns with a dragon in them and whatever others keep in a part of their own. */
    private static boolean full(ItemStack stack) {
        for (DataComponentType<?> part : stack.getComponentsPatch().keySet()) {
            Object inside = stack.get(part);
            if (inside == null) continue;
            if (part == DataComponents.ENTITY_DATA || part == DataComponents.CONTAINER_LOOT || holds(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(part))) return true;
            if (inside instanceof ItemContainerContents all && all.nonEmptyItemCopyStream().findAny().isPresent() || inside instanceof BundleContents bundle && !bundle.isEmpty() || inside instanceof ChargedProjectiles shots && !shots.isEmpty()) return true;
        }
        return false;
    }

    private static boolean holds(@Nullable Identifier part) {
        if (part == null || part.getNamespace().equals("minecraft")) return false;
        String s = part.getPath();
        return s.contains("entity") || s.contains("dragon_horn") || s.contains("dragon_data") || s.contains("stone_status") || s.contains("captured") || s.contains("owner");
    }

    /** What it is. Several at once: a bow is something for a smith and for a hunter. The one that says most comes first. */
    static Set<Goods> of(ItemStack stack) {
        Set<Goods> all = new java.util.LinkedHashSet<>();
        Item item = stack.getItem();
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        String path = id.getPath(), space = id.getNamespace();
        boolean vanilla = space.equals("minecraft");
        if (stack.is(ItemTags.ARROWS) || path.endsWith("_arrow") || path.equals("bolt") || path.contains("quiver") || path.endsWith("_bolt") || path.equals("snowball") || stack.is(QUIVERS)) all.add(SHOT);
        if (stack.has(DataComponents.POTION_CONTENTS) && !all.contains(SHOT)) all.add(POTION);
        if (stack.has(DataComponents.STORED_ENCHANTMENTS)) all.add(PAPER);
        if (space.equals("dragon_grimoires") || path.startsWith("golden_rune") || path.contains("grimoire")) all.add(PAPERS.contains(path) ? PAPER : MAGIC);
        var worn = stack.get(DataComponents.EQUIPPABLE);
        boolean gear = stack.isDamageableItem();
        if (all.isEmpty() && (stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR) || stack.is(ARMOURS) && !path.contains("horse") && !path.contains("nautilus") || worn != null && gear && worn.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR || stack.has(DataComponents.BLOCKS_ATTACKS) && gear)) all.add(ARMOUR);
        if (path.contains("horse_armor") || path.contains("nautilus_armor") || path.contains("hippogryph_armor") || stack.is(DRAGON_ARMOUR) || stack.is(ItemTags.HARNESSES)) {
            all.add(BEAST);
            all.add(ARMOUR);
        }
        if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES) || stack.is(ItemTags.AXES)) all.add(TOOL);
        if (stack.is(MELEE) || stack.is(MELEE_ONE) || stack.is(RANGED) || stack.is(ItemTags.WEAPON_ENCHANTABLE) || stack.is(ItemTags.BOW_ENCHANTABLE) || stack.is(ItemTags.CROSSBOW_ENCHANTABLE) || stack.is(ItemTags.TRIDENT_ENCHANTABLE) || space.startsWith("spartan") && gear) all.add(ARMS);
        if (all.isEmpty() && (gear && worn == null || stack.is(TOOLS))) all.add(TOOL);
        for (TagKey<Item> at : WORN) if (!all.contains(ARMOUR) && stack.is(at)) all.add(MAGIC);
        if (space.equals("dragon_relics") || SPELLS.contains(path) || stack.is(BLOODS) || stack.is(HEARTS) || path.startsWith("summoning_crystal") || path.contains("pixie") || path.contains("ecto") || path.contains("rune") && !(item instanceof BlockItem)) all.add(MAGIC);
        if (stack.is(EGGS) || path.contains("hippogryph") && !gear && !path.contains("skull") && !path.contains("pattern") || SADDLERY.contains(path) || path.startsWith("dragon_") && (path.endsWith("horn") || path.endsWith("flute") || path.endsWith("stick") || path.endsWith("meal")) || path.equals("sickly_dragon_meal") || path.contains("deathworm_egg") || path.equals("rotten_egg")) all.add(BEAST);
        if (stack.is(INGOTS) || stack.is(NUGGETS) || path.endsWith("_ingot") || path.endsWith("_nugget") || path.contains("bronze_shard") || path.endsWith("_plates") && item instanceof BlockItem || path.contains("copper") && item instanceof BlockItem || metalBlock(path)) all.add(METAL);
        if (stack.is(GEMS) || path.endsWith("_gem") || path.contains("amethyst") && !gear && !path.contains("dragon") && !path.contains("armor") || path.contains("crystal") && !path.startsWith("summoning") && !path.equals("end_crystal") || path.endsWith("diamond_block") || path.endsWith("lapis_block") || path.endsWith("sapphire_block")) all.add(GEM);
        if (stack.is(ORES) || stack.is(RAW) || path.endsWith("_ore") || path.startsWith("raw_") && !stack.has(DataComponents.FOOD) || SMITHY.contains(path) || path.endsWith("_scrap") || path.equals("celestial_debris")) {
            all.add(ORE);
            if (SMITHY.contains(path) || path.endsWith("_scrap")) all.add(METAL);
        }
        if (WIRED.contains(path) || stack.is(ItemTags.RAILS) || stack.is(DUSTS) || item instanceof BlockItem b && (b.getBlock() instanceof ButtonBlock || b.getBlock() instanceof BasePressurePlateBlock)) all.add(WIRE);
        if (stack.is(ItemTags.FISHES) || path.equals("nautilus_shell") || path.endsWith("fish_bucket") || path.equals("salmon_bucket") || path.equals("cod_bucket") || path.equals("fishing_rod")) all.add(FISH);
        boolean grows = item instanceof BlockItem b && (b.getBlock() instanceof VegetationBlock || b.getBlock() instanceof BonemealableBlock && !stack.is(ItemTags.DIRT)) || stack.is(FLOWERS) || stack.is(ItemTags.LEAVES);
        if (stack.is(SEEDS) || stack.is(ItemTags.SAPLINGS) || path.endsWith("_seeds") || path.endsWith("_sapling") || path.equals("bone_meal") || path.endsWith("_sprout")) all.add(SEED);
        if (stack.is(CROPS) || stack.is(MUSHROOMS) || path.equals("wheat") || path.equals("hay_block") || path.equals("sugar_cane") || path.equals("sugar") || path.equals("cactus") || path.equals("pumpkin") || path.equals("melon") || path.equals("carved_pumpkin") || path.equals("bamboo") || path.equals("kelp") || path.equals("cocoa_beans") || path.equals("nether_wart") || path.equals("frost_wart")) all.add(CROP);
        if (stack.has(DataComponents.FOOD) || stack.is(FOODS) || path.equals("cake") || path.equals("mug") || path.endsWith("_stew") || stack.is(DRAGON_FOOD)) all.add(FOOD);
        if (HERDS.contains(path) || stack.is(ItemTags.WOOL)) all.add(HERD);
        if (PREYS.contains(path) || stack.is(BONES) || stack.is(SCALES) || stack.is(SEA_SCALES) || stack.is(SKULLS) || prey(path) && !(item instanceof BlockItem) || path.endsWith("_skull") || path.endsWith("_head") && !path.contains("pattern")) all.add(PREY);
        if (stack.is(ItemTags.CANDLES) || HOLIES.contains(path) || space.equals("dragon_realms") && item instanceof BlockItem) all.add(HOLY);
        if (PAPERS.contains(path) || path.endsWith("_pattern") || path.startsWith("banner_pattern") || path.endsWith("_map") || path.endsWith("_smithing_template") || path.equals("theogony") || path.equals("edda") || path.equals("tablet_fragment")) all.add(PAPER);
        if (stack.is(ItemTags.WOOL) || stack.is(ItemTags.WOOL_CARPETS) || stack.is(ItemTags.BANNERS) || stack.is(ItemTags.DYES) || path.endsWith("_dye") || item instanceof BlockItem b && b.getBlock() instanceof BedBlock || path.endsWith("_cushion") || path.endsWith("_silk") || path.endsWith("_carpet") || path.endsWith("_felt")) all.add(CLOTH);
        if (stack.is(DISCS) || stack.has(DataComponents.JUKEBOX_PLAYABLE) || path.equals("lute") || path.equals("goat_horn") || path.equals("jukebox") || path.equals("note_block") || path.startsWith("disc_")) all.add(MUSIC);
        if (CAMPS.contains(path) || path.endsWith("_torch") || path.endsWith("lantern")) all.add(CAMP);
        if (item instanceof BoatItem || item instanceof MinecartItem || path.endsWith("_minecart") || path.endsWith("_boat") || path.endsWith("_raft") || ROADS.contains(path) || path.endsWith("bundle") || stack.is(PACKS) || stack.is(UPGRADES) || space.equals("dragon_packs") || path.endsWith("_seeker") || path.endsWith("_casket")) all.add(ROAD);
        if (item instanceof BlockItem) {
            boolean wood = stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_SLABS) || stack.is(ItemTags.WOODEN_FENCES) || stack.is(ItemTags.FENCE_GATES) || stack.is(ItemTags.WOODEN_DOORS) || stack.is(ItemTags.WOODEN_TRAPDOORS) || stack.is(ItemTags.SIGNS)
                    || stack.is(ItemTags.HANGING_SIGNS) || stack.is(ItemTags.BAMBOO_BLOCKS) || path.contains("_planks") || path.endsWith("_wood") || path.endsWith("_log") || path.endsWith("_stem") || path.endsWith("_hyphae");
            if (wood) all.add(WOOD);
            else if (grows && all.isEmpty()) all.add(SEED);
            else if (home(stack, item, path)) all.add(HOME);
            else if (all.isEmpty() || all.equals(Set.of(METAL)) || all.equals(Set.of(HERD, CLOTH))) all.add(stone(path) ? STONE : BUILD);
        }
        if (path.equals("stick") || path.equals("bowl")) all.add(WOOD);
        if (path.equals("clay_ball") || path.endsWith("brick") && !(item instanceof BlockItem)) all.add(STONE);
        if (path.equals("painting") || path.endsWith("item_frame") || path.equals("armor_stand") || path.endsWith("pottery_sherd") || path.equals("broom")) all.add(HOME);
        if (all.isEmpty() && (stack.is(RODS) || path.endsWith("_rod") || path.endsWith("_powder") || path.endsWith("_charge"))) all.add(MAGIC);
        if (all.isEmpty() && item instanceof BucketItem || all.isEmpty() && stack.is(BUCKETS)) all.add(BEAST);
        // what the gods have left behind, and the parts of arms
        if (all.isEmpty() && space.equals("olympus_wrath")) all.add(HOLY);
        if (all.isEmpty() && space.startsWith("spartan")) all.add(ARMS);
        if (all.isEmpty()) all.add(ODD);
        return all;
    }

    private static boolean metalBlock(String path) {
        return path.endsWith("iron_block") || path.endsWith("gold_block") || path.endsWith("silver_block") || path.endsWith("netherite_block") || path.endsWith("bronze_block") || path.endsWith("aetherite_block") || path.startsWith("dragonsteel_") && path.endsWith("_block") || path.endsWith("_pile") || path.endsWith("chain") || path.equals("chain_sticky") || path.endsWith("lightning_rod");
    }

    private static boolean prey(String path) {
        for (String s : new String[]{"leather", "chitin", "scale", "tusk", "fang", "talon", "feather", "eye", "horn", "bone", "hide", "tounge", "tongue", "fin", "skull", "flesh", "heart", "silk", "claw", "essence", "ember", "shard", "tear", "stinger", "core", "rime"}) if (path.contains(s)) return true;
        return false;
    }

    private static boolean stone(String path) {
        for (String s : new String[]{"stone", "granite", "diorite", "andesite", "deepslate", "tuff", "basalt", "marble", "gravel", "sand", "dirt", "clay", "calcite", "obsidian", "netherrack", "aetherrack", "ice", "mud", "soil", "nylium", "prismarine", "quartz", "magma", "end_stone", "brick"}) if (path.contains(s)) return true;
        return false;
    }

    private static boolean home(ItemStack stack, Item item, String path) {
        if (item instanceof BlockItem b && b.getBlock() instanceof LanternBlock || stack.is(GLASS) || stack.is(PANES)) return true;
        for (String s : new String[]{"lantern", "lamp", "flower_pot", "shelf", "decorated_pot", "table", "furnace", "smoker", "loom", "stonecutter", "composter", "barrel", "chest", "brazier", "amphora", "statue", "podium", "trophy", "froglight", "candle", "shulker_box", "petrified_"}) if (path.contains(s)) return true;
        return false;
    }
}
