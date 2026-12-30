package dragonskills;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A node of the tree. Every path has twenty-six: the twelve of its trunk, two ways of six that leave it to the left and to the right, a bridge to the next path and one beyond the last of the trunk.
 * Its place, what it needs before and its price come from the slot (see {@link #SLOTS}).
 * Skills are either attributes that the player gets, or a number that the classes in <code>effect</code> look up.
 */
public final class Skill {
    /** @param along distance from the centre, side: to the right of the path, both in units of the screen; needs: any of these slots */
    public record Slot(float along, float side, int cost, int... needs) {
    }

    /** Two shapes, that alternate so that neighbours fit together. What is added goes to the end: the last skill of a trunk is always number {@link #LAST}. */
    public static final Slot[][] SLOTS = {{
            new Slot(1.9F, 0, 1), new Slot(2.9F, -0.6F, 1, 0), new Slot(2.9F, 0.6F, 1, 0),
            new Slot(3.9F, -1.0F, 1, 1), new Slot(3.9F, 0, 1, 1, 2), new Slot(3.9F, 1.0F, 1, 2),
            new Slot(5.0F, -1.2F, 1, 3), new Slot(5.0F, 0, 1, 4), new Slot(5.0F, 1.2F, 1, 5),
            new Slot(6.4F, 0, 5, 6, 7, 8),
            new Slot(6.1F, -1.35F, 1, 6), new Slot(6.1F, 1.35F, 1, 8),
            new Slot(7.15F, -1.75F, 1, 10), new Slot(8.1F, -2.4F, 1, 12), new Slot(8.1F, -1.2F, 1, 12), new Slot(9.15F, -2.75F, 1, 13), new Slot(9.15F, -1.4F, 1, 14), new Slot(10.4F, -2.1F, 5, 15, 16),
            new Slot(7.15F, 1.75F, 1, 11), new Slot(8.1F, 1.2F, 1, 18), new Slot(8.1F, 2.4F, 1, 18), new Slot(9.15F, 1.4F, 1, 19), new Slot(9.15F, 2.75F, 1, 20), new Slot(10.4F, 2.1F, 5, 21, 22),
            new Slot(6.2F, 2.257F, 1, 11), new Slot(7.95F, 0, 8, 9)}, {
            new Slot(1.9F, 0, 1), new Slot(2.8F, -0.55F, 1, 0), new Slot(2.8F, 0.55F, 1, 0),
            new Slot(3.7F, 0, 1, 1, 2), new Slot(4.0F, -1.02F, 1, 1), new Slot(4.0F, 1.02F, 1, 2),
            new Slot(4.8F, -0.6F, 1, 3), new Slot(4.8F, 0.6F, 1, 3), new Slot(5.7F, 0, 1, 6, 7),
            new Slot(6.9F, 0, 5, 8),
            new Slot(5.4F, -1.5F, 1, 4), new Slot(5.4F, 1.5F, 1, 5),
            new Slot(6.75F, -1.5F, 1, 10), new Slot(7.75F, -2.2F, 1, 12), new Slot(7.85F, -1.0F, 1, 12), new Slot(8.9F, -1.65F, 1, 13, 14), new Slot(9.55F, -2.85F, 1, 13), new Slot(10.4F, -1.8F, 5, 15, 16),
            new Slot(6.75F, 1.5F, 1, 11), new Slot(7.85F, 1.0F, 1, 18), new Slot(7.75F, 2.2F, 1, 18), new Slot(8.9F, 1.65F, 1, 19, 20), new Slot(9.55F, 2.85F, 1, 20), new Slot(10.4F, 1.8F, 5, 21, 22),
            new Slot(6.2F, 2.257F, 1, 11), new Slot(8.55F, 0, 8, 9)}};
    /** the last of the trunk, those of the two ways, the bridge to the next path, what is beyond the trunk, and where a way leaves it on each side */
    public static final int LAST = 9, LEFT_LAST = 17, RIGHT_LAST = 23, BRIDGE = 24, BEYOND = 25, LEFT_DOOR = 10, RIGHT_DOOR = 11;
    /** Points that must be in a path before its last skill. */
    public static final int CAPSTONE_POINTS = 15;

    /** The first three ranks give all, those after them three quarters. */
    private static final float[] STEPS = {1, 2, 3, 3.75F, 4.5F, 5.25F};

    public static final List<Skill> ALL = new ArrayList<>();
    private static final Map<String, Skill> BY_ID = new LinkedHashMap<>();
    private static final Operation ADD = Operation.ADD_VALUE, BASE = Operation.ADD_MULTIPLIED_BASE, TOTAL = Operation.ADD_MULTIPLIED_TOTAL;

    public record Bonus(Identifier attribute, double amount, Operation operation) {
        public Optional<? extends Holder<Attribute>> holder() {
            return BuiltInRegistries.ATTRIBUTE.get(this.attribute);
        }
    }

    // ---- mage: attributes of Dragon Grimoires
    public static final Skill MANA_WELL = skill(Branch.MAGE, "mana_well", 6, 20).gives("dragon_grimoires:max_mana", 20, ADD);
    public static final Skill MANA_FLOW = skill(Branch.MAGE, "mana_flow", 6, 1).gives("dragon_grimoires:mana_regen", 1, ADD);
    public static final Skill FRUGAL = skill(Branch.MAGE, "frugal", 6, 6);
    public static final Skill EMBER_STORM = skill(Branch.MAGE, "ember_storm", 6, 8).gives("dragon_grimoires:fire_power", 0.08, ADD).gives("dragon_grimoires:lightning_power", 0.08, ADD).gives("dragon_grimoires:arcane_power", 0.08, ADD);
    public static final Skill FROST_TIDE = skill(Branch.MAGE, "frost_tide", 6, 8).gives("dragon_grimoires:ice_power", 0.08, ADD).gives("dragon_grimoires:water_power", 0.08, ADD);
    public static final Skill ROOT_GALE = skill(Branch.MAGE, "root_gale", 6, 8).gives("dragon_grimoires:plant_power", 0.08, ADD).gives("dragon_grimoires:earth_power", 0.08, ADD)
            .gives("dragon_grimoires:wind_power", 0.08, ADD);
    public static final Skill MANA_SHIELD = skill(Branch.MAGE, "mana_shield", 4, 15);
    public static final Skill QUICK_MIND = skill(Branch.MAGE, "quick_mind", 6, 8);
    public static final Skill RESONANCE = skill(Branch.MAGE, "resonance", 4, 10);
    public static final Skill ARCHMAGE = skill(Branch.MAGE, "archmage", 3, 15, 20).table(15, 25, 35).keeps(20);
    public static final Skill SCHOLAR = skill(Branch.MAGE, "scholar", 6, 8);
    public static final Skill OVERFLOW = skill(Branch.MAGE, "overflow", 6, 5);

    // ---- warrior
    public static final Skill BRUTE = skill(Branch.WARRIOR, "brute", 6, 5).gives("minecraft:attack_damage", 0.05, TOTAL);
    public static final Skill TOUGH_SKIN = skill(Branch.WARRIOR, "tough_skin", 6, 1).gives("minecraft:armor", 1, ADD);
    public static final Skill VITALITY = skill(Branch.WARRIOR, "vitality", 6, 1).gives("minecraft:max_health", 2, ADD);
    public static final Skill GIANT_ARMS = skill(Branch.WARRIOR, "giant_arms", 6, 7);
    public static final Skill IRON_GUARD = skill(Branch.WARRIOR, "iron_guard", 4, 15, 1).gives("minecraft:knockback_resistance", 0.15, ADD).gives("minecraft:armor_toughness", 1, ADD);
    public static final Skill LIFESTEAL = skill(Branch.WARRIOR, "lifesteal", 4, 4);
    public static final Skill EXECUTION = skill(Branch.WARRIOR, "execution", 4, 15);
    public static final Skill FURY = skill(Branch.WARRIOR, "fury", 6, 2);
    public static final Skill DRAGON_SLAYER = skill(Branch.WARRIOR, "dragon_slayer", 6, 7);
    public static final Skill LAST_STAND = skill(Branch.WARRIOR, "last_stand", 3, 30, 5).table(30, 50, 70).keeps(5);
    public static final Skill FIRST_BLOOD = skill(Branch.WARRIOR, "first_blood", 6, 8);
    public static final Skill SHIELD_WALL = skill(Branch.WARRIOR, "shield_wall", 6, 15, 8);

    // ---- smith
    public static final Skill TEMPER = skill(Branch.SMITH, "temper", 6, 10);
    public static final Skill FRIENDLY_ANVIL = skill(Branch.SMITH, "friendly_anvil", 6, 15);
    public static final Skill FITTED_ARMOR = skill(Branch.SMITH, "fitted_armor", 6, 5).gives("minecraft:armor", 0.05, TOTAL);
    public static final Skill DOUBLE_POUR = skill(Branch.SMITH, "double_pour", 6, 8);
    public static final Skill DRAGON_BELLOWS = skill(Branch.SMITH, "dragon_bellows", 6, 25);
    public static final Skill FORGE_SKIN = skill(Branch.SMITH, "forge_skin", 4, 20).gives("minecraft:burning_time", -0.2, BASE);
    public static final Skill UPKEEP = skill(Branch.SMITH, "upkeep", 4, 2);
    public static final Skill DRAGON_EDGE = skill(Branch.SMITH, "dragon_edge", 6, 5);
    public static final Skill SISTER_SCALES = skill(Branch.SMITH, "sister_scales", 4, 8);
    public static final Skill LEGEND = skill(Branch.SMITH, "legend", 3, 25, 6).table(25, 40, 55).keeps(6);
    public static final Skill FINE_WORK = skill(Branch.SMITH, "fine_work", 6, 8);
    public static final Skill SALVAGE = skill(Branch.SMITH, "salvage", 6, 15);

    // ---- miner
    public static final Skill MINER_ARM = skill(Branch.MINER, "miner_arm", 6, 8).gives("minecraft:block_break_speed", 0.08, BASE);
    public static final Skill RICH_VEIN = skill(Branch.MINER, "rich_vein", 6, 8);
    public static final Skill ROCK_BODY = skill(Branch.MINER, "rock_body", 4, 15);
    public static final Skill GEM_HUNTER = skill(Branch.MINER, "gem_hunter", 6, 0.5F);
    public static final Skill CAVE_EYES = skill(Branch.MINER, "cave_eyes", 1);
    public static final Skill LONG_ARM = skill(Branch.MINER, "long_arm", 4, 0.5F).gives("minecraft:block_interaction_range", 0.5, ADD);
    public static final Skill PICK_RHYTHM = skill(Branch.MINER, "pick_rhythm", 4, 4);
    public static final Skill WHOLE_VEIN = skill(Branch.MINER, "whole_vein", 6, 4);
    public static final Skill LAIR_LOOTER = skill(Branch.MINER, "lair_looter", 4, 25);
    public static final Skill ORE_SENSE = skill(Branch.MINER, "ore_sense", 3, 9).table(9, 12, 15);
    public static final Skill DEEP_STRENGTH = skill(Branch.MINER, "deep_strength", 6, 3);
    public static final Skill LUCKY_STRIKE = skill(Branch.MINER, "lucky_strike", 6, 2);

    // ---- cook
    public static final Skill LIVELY_STOVE = skill(Branch.COOK, "lively_stove", 6, 20).table(20, 40, 60, 80, 100, 120);
    public static final Skill STACKED_WOOD = skill(Branch.COOK, "stacked_wood", 4, 20);
    public static final Skill HEARTY_EATER = skill(Branch.COOK, "hearty_eater", 6, 15);
    public static final Skill EXTRA_PORTION = skill(Branch.COOK, "extra_portion", 6, 8);
    public static final Skill GENEROUS_GARDEN = skill(Branch.COOK, "generous_garden", 6, 15);
    public static final Skill GOOD_LINE = skill(Branch.COOK, "good_line", 4, 20);
    public static final Skill HOME_COOKING = skill(Branch.COOK, "home_cooking", 4, 4);
    public static final Skill DRAGON_STEW = skill(Branch.COOK, "dragon_stew", 4, 45);
    public static final Skill FEAST = skill(Branch.COOK, "feast", 4, 30, 2).table(30, 55, 80, 100);
    public static final Skill DRAGON_CHEF = skill(Branch.COOK, "dragon_chef", 3, 5).table(5, 10, 15);
    public static final Skill GOOD_DRINK = skill(Branch.COOK, "good_drink", 6, 15);
    public static final Skill FULL_HEART = skill(Branch.COOK, "full_heart", 6, 3);

    // ---- tamer
    public static final Skill BOND = skill(Branch.TAMER, "bond", 6, 8);
    public static final Skill THICK_SCALES = skill(Branch.TAMER, "thick_scales", 6, 7);
    public static final Skill NURSERY = skill(Branch.TAMER, "nursery", 6, 30);
    public static final Skill FULL_BELLY = skill(Branch.TAMER, "full_belly", 4, 25);
    public static final Skill LIFE_TIE = skill(Branch.TAMER, "life_tie", 4, 1);
    public static final Skill INCUBATOR = skill(Branch.TAMER, "incubator", 4, 50);
    public static final Skill DRAGON_RIDER = skill(Branch.TAMER, "dragon_rider", 4, 15);
    public static final Skill FIERCE_BREATH = skill(Branch.TAMER, "fierce_breath", 6, 10);
    public static final Skill DRAGON_GIFTS = skill(Branch.TAMER, "dragon_gifts", 4, 10);
    public static final Skill DRAGON_SOUL = skill(Branch.TAMER, "dragon_soul", 3, 15, 25).table(15, 25, 35).keeps(25);
    public static final Skill PACK_LEADER = skill(Branch.TAMER, "pack_leader", 6, 2);
    public static final Skill SWIFT_SADDLE = skill(Branch.TAMER, "swift_saddle", 6, 6);

    // ---- archer
    public static final Skill STEADY_HAND = skill(Branch.ARCHER, "steady_hand", 6, 5);
    public static final Skill QUICK_DRAW = skill(Branch.ARCHER, "quick_draw", 6, 10);
    public static final Skill ARROW_KEEPER = skill(Branch.ARCHER, "arrow_keeper", 6, 20).table(20, 40, 60, 75, 85, 95);
    public static final Skill HAWK_EYE = skill(Branch.ARCHER, "hawk_eye", 6, 7);
    public static final Skill SWIFT_ARROW = skill(Branch.ARCHER, "swift_arrow", 4, 8);
    public static final Skill HUNTER_STEP = skill(Branch.ARCHER, "hunter_step", 4, 2);
    public static final Skill LONG_SHOT = skill(Branch.ARCHER, "long_shot", 4, 12);
    public static final Skill SKY_HUNTER = skill(Branch.ARCHER, "sky_hunter", 4, 12);
    public static final Skill HUNTER_MARK = skill(Branch.ARCHER, "hunter_mark", 4, 6);
    public static final Skill DRAGON_ARROW = skill(Branch.ARCHER, "dragon_arrow", 3, 4, 60).table(4, 3, 2).keeps(60);
    public static final Skill TWIN_ARROW = skill(Branch.ARCHER, "twin_arrow", 6, 5);
    public static final Skill PATIENT_HUNTER = skill(Branch.ARCHER, "patient_hunter", 6, 6);

    // ---- rogue
    public static final Skill LIGHT_FEET = skill(Branch.ROGUE, "light_feet", 6, 4).gives("minecraft:movement_speed", 0.04, BASE);
    public static final Skill QUICK_HANDS = skill(Branch.ROGUE, "quick_hands", 6, 5).gives("minecraft:attack_speed", 0.05, BASE);
    public static final Skill CAT_LEAP = skill(Branch.ROGUE, "cat_leap", 4, 12, 1.5F).gives("minecraft:jump_strength", 0.12, BASE).gives("minecraft:safe_fall_distance", 1.5, ADD);
    public static final Skill DOUBLE_JUMP = skill(Branch.ROGUE, "double_jump", 2, 1);
    public static final Skill SHADOW = skill(Branch.ROGUE, "shadow", 4, 25, 20).gives("minecraft:sneaking_speed", 0.25, BASE);
    public static final Skill THROWN_EDGE = skill(Branch.ROGUE, "thrown_edge", 6, 8);
    public static final Skill BACKSTAB = skill(Branch.ROGUE, "backstab", 6, 15);
    public static final Skill EVASION = skill(Branch.ROGUE, "evasion", 6, 4);
    public static final Skill DEEP_POCKETS = skill(Branch.ROGUE, "deep_pockets", 4, 10);
    public static final Skill SHADOW_MASTER = skill(Branch.ROGUE, "shadow_master", 3, 50).table(50, 75, 100);
    public static final Skill LIGHT_FINGERS = skill(Branch.ROGUE, "light_fingers", 6, 10);
    public static final Skill POISONED_EDGE = skill(Branch.ROGUE, "poisoned_edge", 6, 8);

    // ---- charisma: people
    public static final Skill HAGGLER = skill(Branch.CHARISMA, "haggler", 6, 4);
    public static final Skill SILVER_TONGUE = skill(Branch.CHARISMA, "silver_tongue", 6, 15, 8);
    public static final Skill GOOD_SELLER = skill(Branch.CHARISMA, "good_seller", 6, 8);
    /** read by name by whoever has companions: the ranks 3 and 6 are one more of them */
    public static final Skill LEADER = skill(Branch.CHARISMA, "leader", 6, 5, 4).even();
    public static final Skill GOOD_COMPANY = skill(Branch.CHARISMA, "good_company", 6, 1.5F);
    public static final Skill ERRAND_RUNNER = skill(Branch.CHARISMA, "errand_runner", 6, 10);
    public static final Skill GUEST = skill(Branch.CHARISMA, "guest", 4, 25);
    public static final Skill STORYTELLER = skill(Branch.CHARISMA, "storyteller", 6, 12);
    public static final Skill INSPIRE = skill(Branch.CHARISMA, "inspire", 4, 3);
    public static final Skill CROWNLESS = skill(Branch.CHARISMA, "crownless", 3, 6).table(6, 10, 15);
    public static final Skill GOOD_NAME = skill(Branch.CHARISMA, "good_name", 6, 10);
    public static final Skill GOOD_STAR = skill(Branch.CHARISMA, "good_star", 6, 0.5F).gives("minecraft:luck", 0.5, ADD);

    // ==== the ways: for every path six to the left, six to the right, the bridge to the next one and what is beyond the trunk

    // ---- mage: weaver, cataclysm
    public static final Skill MEDITATION = way(Branch.MAGE, "meditation", 40, 80, 120);
    public static final Skill PAIN_TEACHES = way(Branch.MAGE, "pain_teaches", 4, 7, 10);
    public static final Skill RUNE_CLOAK = way(Branch.MAGE, "rune_cloak", 3, 5, 7);
    public static final Skill MANA_THIRST = way(Branch.MAGE, "mana_thirst", 3, 5, 7);
    /** read by Dragon Relics */
    public static final Skill RELIC_TONGUE = way(Branch.MAGE, "relic_tongue", 10, 18, 25);
    public static final Skill TIME_WEAVER = way(Branch.MAGE, "time_weaver", 8, 14, 20);
    public static final Skill ELEMENT_BRAND = way(Branch.MAGE, "element_brand", 15, 30, 45);
    public static final Skill REACTION = way(Branch.MAGE, "reaction", 8, 12, 16);
    public static final Skill SPELL_CHAIN = way(Branch.MAGE, "spell_chain", 2, 3, 4);
    public static final Skill WILD_SPARK = way(Branch.MAGE, "wild_spark", 4, 7, 10);
    public static final Skill MAGE_BLOOD = way(Branch.MAGE, "mage_blood", 3, 6, 9).gives("dragon_grimoires:fire_power", 0.03, ADD).gives("dragon_grimoires:ice_power", 0.03, ADD).gives("dragon_grimoires:lightning_power", 0.03, ADD)
            .gives("dragon_grimoires:water_power", 0.03, ADD).gives("dragon_grimoires:plant_power", 0.03, ADD).gives("dragon_grimoires:earth_power", 0.03, ADD).gives("dragon_grimoires:wind_power", 0.03, ADD).gives("dragon_grimoires:arcane_power", 0.03, ADD);
    public static final Skill CATACLYSM = way(Branch.MAGE, "cataclysm", 15, 25, 35);
    public static final Skill SPELLBLADE = way(Branch.MAGE, "spellblade", 8, 12, 16);
    public static final Skill ARCANE_ECHO = way(Branch.MAGE, "arcane_echo");

    // ---- warrior: berserker, sentinel
    public static final Skill BLOODLUST = way(Branch.WARRIOR, "bloodlust", 5, 10, 15);
    public static final Skill CLEAVE = way(Branch.WARRIOR, "cleave", 1, 2, 3);
    public static final Skill BATTLE_RHYTHM = way(Branch.WARRIOR, "battle_rhythm", 1, 1.5F, 2);
    public static final Skill SECOND_WIND = way(Branch.WARRIOR, "second_wind", 10, 15, 20);
    public static final Skill GODSLAYER = way(Branch.WARRIOR, "godslayer", 4, 7, 10);
    public static final Skill EARTHSHAKER = way(Branch.WARRIOR, "earthshaker", 25, 40, 55);
    public static final Skill ROOTED = way(Branch.WARRIOR, "rooted", 3, 5, 7);
    public static final Skill GUARDIAN = way(Branch.WARRIOR, "guardian", 5, 9, 13);
    public static final Skill COUNTER = way(Branch.WARRIOR, "counter", 8, 12, 16);
    public static final Skill UNBOWED = way(Branch.WARRIOR, "unbowed", 15, 30, 45);
    public static final Skill SEAL_BREAKER = way(Branch.WARRIOR, "seal_breaker", 30, 60, 100);
    public static final Skill BASTION = way(Branch.WARRIOR, "bastion", 5, 8, 10);
    public static final Skill FIELD_REPAIR = way(Branch.WARRIOR, "field_repair", 3, 6, 9);
    public static final Skill COLOSSUS = way(Branch.WARRIOR, "colossus");

    // ---- smith: armourer, smelter
    public static final Skill WHETSTONE = way(Branch.SMITH, "whetstone", 3, 5, 7);
    public static final Skill SPIKED_PLATES = way(Branch.SMITH, "spiked_plates", 1, 2, 3);
    public static final Skill FULL_PLATE = way(Branch.SMITH, "full_plate", 1, 2, 3).also(5, 10, 15);
    public static final Skill GOOD_PATCH = way(Branch.SMITH, "good_patch", 10, 20, 30);
    public static final Skill NO_GRUDGE = way(Branch.SMITH, "no_grudge", 33, 67, 100);
    public static final Skill DRAGON_SHELL = way(Branch.SMITH, "dragon_shell", 1, 1.5F, 2);
    public static final Skill THRIFTY_SMITH = way(Branch.SMITH, "thrifty_smith", 10, 20, 30);
    public static final Skill FORGE_CHILD = way(Branch.SMITH, "forge_child", 6, 5, 4);
    public static final Skill FIRE_LESSONS = way(Branch.SMITH, "fire_lessons", 3, 5, 7);
    public static final Skill KEEN_TOOLS = way(Branch.SMITH, "keen_tools", 5, 10, 15).also(2, 3, 4);
    public static final Skill WISE_WHEEL = way(Branch.SMITH, "wise_wheel", 50, 100, 150);
    public static final Skill AWAKENED_STEEL = way(Branch.SMITH, "awakened_steel", 10, 8, 6).also(4, 5, 6);
    public static final Skill HOT_PICK = way(Branch.SMITH, "hot_pick", 15, 30, 45);
    public static final Skill LIVING_STEEL = way(Branch.SMITH, "living_steel");

    // ---- miner: prospector, caver
    public static final Skill GEOLOGIST = way(Branch.MINER, "geologist", 25, 50, 75);
    public static final Skill CRYSTAL_HAND = way(Branch.MINER, "crystal_hand", 15, 30, 45);
    public static final Skill HARD_BREAKER = way(Branch.MINER, "hard_breaker", 40, 80, 120);
    public static final Skill SIFTER = way(Branch.MINER, "sifter", 3, 6, 9);
    public static final Skill PICK_CARE = way(Branch.MINER, "pick_care", 15, 30, 45);
    public static final Skill GROWING_VEIN = way(Branch.MINER, "growing_vein", 5, 8, 12);
    public static final Skill MINE_LUNGS = way(Branch.MINER, "mine_lungs", 100, 200, 300).gives("minecraft:oxygen_bonus", 1, ADD);
    public static final Skill MOUNTAIN_GOAT = way(Branch.MINER, "mountain_goat").gives("minecraft:step_height", 0.5, ADD);
    public static final Skill SAPPER = way(Branch.MINER, "sapper", 30, 60, 90);
    public static final Skill BAT_EARS = way(Branch.MINER, "bat_ears", 8, 12, 16);
    public static final Skill DARK_DWELLER = way(Branch.MINER, "dark_dweller", 3, 5, 7);
    public static final Skill TUNNEL_KING = way(Branch.MINER, "tunnel_king", 2, 4, 8);
    public static final Skill FORAGER = way(Branch.MINER, "forager", 2, 4, 6);
    public static final Skill MOTHER_LODE = way(Branch.MINER, "mother_lode");

    // ---- cook: gardener, innkeeper
    public static final Skill GREEN_THUMB = way(Branch.COOK, "green_thumb", 25, 50, 75);
    public static final Skill RESOW = way(Branch.COOK, "resow", 33, 67, 100);
    public static final Skill BEE_FRIEND = way(Branch.COOK, "bee_friend", 33, 67, 100);
    public static final Skill PATIENT_ANGLER = way(Branch.COOK, "patient_angler", 15, 30, 45);
    public static final Skill COMPOST = way(Branch.COOK, "compost", 20, 35, 50);
    public static final Skill GREAT_HARVEST = way(Branch.COOK, "great_harvest", 1, 2, 3);
    public static final Skill SPICES = way(Branch.COOK, "spices", 30, 60, 90);
    public static final Skill IRON_STOMACH = way(Branch.COOK, "iron_stomach");
    public static final Skill LEFTOVERS = way(Branch.COOK, "leftovers", 10, 18, 25);
    public static final Skill REVIVING_SWIG = way(Branch.COOK, "reviving_swig", 1, 1.5F, 2);
    public static final Skill SLOW_FIRE = way(Branch.COOK, "slow_fire", 15, 30, 45);
    public static final Skill HERO_FEAST = way(Branch.COOK, "hero_feast", 2, 4, 6);
    public static final Skill TREATS = way(Branch.COOK, "treats", 15, 30, 45);
    public static final Skill SHARED_TABLE = way(Branch.COOK, "shared_table");

    // ---- tamer: shepherd, rider
    public static final Skill BIG_LITTER = way(Branch.TAMER, "big_litter", 15, 30, 45);
    public static final Skill STRONG_BLOOD = way(Branch.TAMER, "strong_blood", 15, 30, 45);
    public static final Skill GRATEFUL_FLOCK = way(Branch.TAMER, "grateful_flock", 30, 60, 90);
    public static final Skill HARDY_BEASTS = way(Branch.TAMER, "hardy_beasts", 25, 50, 75);
    public static final Skill SURE_HOOVES = way(Branch.TAMER, "sure_hooves", 50, 100).also(15, 30);
    public static final Skill ALPHA = way(Branch.TAMER, "alpha", 3, 6, 9);
    public static final Skill SKY_ACE = way(Branch.TAMER, "sky_ace", 4, 7, 10);
    public static final Skill DRAGON_TONGUE = way(Branch.TAMER, "dragon_tongue", 20, 35, 50);
    public static final Skill SCALE_SHIELD = way(Branch.TAMER, "scale_shield", 10, 20, 30);
    public static final Skill RIDER_LEAP = way(Branch.TAMER, "rider_leap");
    public static final Skill ROYAL_FODDER = way(Branch.TAMER, "royal_fodder", 5, 10, 15);
    public static final Skill LINEAGE_GIFT = way(Branch.TAMER, "lineage_gift", 5, 10, 15);
    public static final Skill HORSE_ARCHER = way(Branch.TAMER, "horse_archer", 4, 7, 10);
    public static final Skill HEED_CALL = way(Branch.TAMER, "heed_call");

    // ---- archer: ranger, marksman
    public static final Skill FLETCHER = way(Branch.ARCHER, "fletcher", 2, 3, 4);
    public static final Skill CAMOUFLAGE = way(Branch.ARCHER, "camouflage", 15, 30, 45);
    public static final Skill FOREST_FEET = way(Branch.ARCHER, "forest_feet", 4, 7, 10);
    public static final Skill PINNING_SHOT = way(Branch.ARCHER, "pinning_shot", 15, 30, 45);
    public static final Skill GIANT_HUNTER = way(Branch.ARCHER, "giant_hunter", 4, 7, 10);
    public static final Skill WILD_HUNT = way(Branch.ARCHER, "wild_hunt", 8, 12, 16);
    public static final Skill HEAD_SHOT = way(Branch.ARCHER, "head_shot", 8, 12, 16);
    public static final Skill PIERCING_TIP = way(Branch.ARCHER, "piercing_tip", 10, 20, 30);
    public static final Skill CROSSBOWMAN = way(Branch.ARCHER, "crossbowman", 4, 7, 10);
    public static final Skill RICOCHET = way(Branch.ARCHER, "ricochet", 15, 25, 35);
    public static final Skill COLD_BLOOD = way(Branch.ARCHER, "cold_blood", 5, 8, 12);
    public static final Skill ONE_ARROW = way(Branch.ARCHER, "one_arrow", 30, 45, 60);
    public static final Skill SHADOW_SHOT = way(Branch.ARCHER, "shadow_shot", 8, 12, 16);
    public static final Skill ARROW_STORM = way(Branch.ARCHER, "arrow_storm");

    // ---- rogue: acrobat, assassin
    public static final Skill DASH = way(Branch.ROGUE, "dash", 4, 5, 6).also(5, 4, 3);
    public static final Skill WALL_JUMP = way(Branch.ROGUE, "wall_jump", 1, 2, 3);
    public static final Skill TWO_BLADES = way(Branch.ROGUE, "two_blades", 4, 7, 10);
    public static final Skill MOMENTUM = way(Branch.ROGUE, "momentum", 5, 8, 12);
    public static final Skill SLIPPERY = way(Branch.ROGUE, "slippery", 2, 3, 4);
    public static final Skill SWOOP = way(Branch.ROGUE, "swoop", 40, 60, 80);
    public static final Skill CAT_PAWS = way(Branch.ROGUE, "cat_paws");
    public static final Skill VENOM_LORE = way(Branch.ROGUE, "venom_lore", 30, 60, 100).also(4, 7, 10);
    public static final Skill TREASURE_NOSE = way(Branch.ROGUE, "treasure_nose", 8, 12, 16);
    public static final Skill CUTPURSE = way(Branch.ROGUE, "cutpurse", 10, 20, 30);
    public static final Skill NIGHT_WALKER = way(Branch.ROGUE, "night_walker", 4, 7, 10);
    public static final Skill ASSASSIN = way(Branch.ROGUE, "assassin", 20, 30, 40);
    /** read by the law of the realms */
    public static final Skill ANGEL_FACE = way(Branch.ROGUE, "angel_face", 15, 30, 45);
    public static final Skill SMOKE_ESCAPE = way(Branch.ROGUE, "smoke_escape");

    // ---- charisma: merchant, captain
    public static final Skill FREE_GIFT = way(Branch.CHARISMA, "free_gift", 5, 10, 15);
    public static final Skill WISE_TRADER = way(Branch.CHARISMA, "wise_trader", 2, 4, 6);
    public static final Skill ENDLESS_STOCK = way(Branch.CHARISMA, "endless_stock", 20, 35, 50);
    public static final Skill ROAD_WALKER = way(Branch.CHARISMA, "road_walker", 6, 10, 15);
    public static final Skill AMONG_PEOPLE = way(Branch.CHARISMA, "among_people", 6, 5, 4);
    public static final Skill MERCHANT_PRINCE = way(Branch.CHARISMA, "merchant_prince", 10, 8, 6);
    public static final Skill FOCUS_FIRE = way(Branch.CHARISMA, "focus_fire", 5, 9, 13);
    public static final Skill FIELD_MEDIC = way(Branch.CHARISMA, "field_medic", 0.5F, 1, 1.5F);
    public static final Skill PRESENCE = way(Branch.CHARISMA, "presence", 15, 30, 45);
    /** read by the friendships of the realms */
    public static final Skill GOOD_FRIEND = way(Branch.CHARISMA, "good_friend", 10, 20, 30);
    public static final Skill BAND_HEART = way(Branch.CHARISMA, "band_heart", 0.5F, 0.75F, 1);
    public static final Skill PROTECTOR = way(Branch.CHARISMA, "protector", 4, 6, 8);
    public static final Skill KIND_MAGIC = way(Branch.CHARISMA, "kind_magic", 1, 2, 3);
    public static final Skill LIVING_LEGEND = way(Branch.CHARISMA, "living_legend");

    public final Branch branch;
    public final String id;
    /** within the path, {@link #LAST} is its last skill */
    public final int slot;
    public final int ranks, cost;
    /** What the text shows for the first rank; the first number is also what {@link #percent} reads. */
    private final float[] perRank;
    /** the first number at every rank */
    private float[] table;
    /** the last numbers of the text that are the same at every rank */
    private float[] keeps = {};
    private boolean even;
    /** the second number at every rank, for those that say it themselves */
    private float @Nullable [] also;
    public final List<Bonus> bonuses = new ArrayList<>();

    private Skill(Branch branch, String id, int ranks, float... perRank) {
        this.branch = branch;
        this.id = id;
        this.slot = (int) ALL.stream().filter(s -> s.branch == branch).count();
        this.ranks = ranks;
        this.cost = this.place().cost();
        this.perRank = perRank;
        this.table = new float[ranks];
        for (int i = 0; i < ranks && perRank.length > 0; i++) this.table[i] = rounded(perRank[0], STEPS[i]);
    }

    /** No number of a text needs a magnifying glass. */
    private static float rounded(float first, float steps) {
        float grain = first >= 4 ? 1 : first >= 1 ? 0.5F : 0.25F;
        return steps <= 3 ? first * steps : Math.round(first * steps / grain) * grain;
    }

    /** What the first number is at each rank, when it does not follow the rule. */
    private Skill table(float... values) {
        this.table = values;
        return this;
    }

    /** The second number grows as much with every rank, as whoever reads the rank counts it. */
    private Skill even() {
        this.even = true;
        return this;
    }

    private Skill keeps(float... values) {
        this.keeps = values;
        return this;
    }

    private static Skill skill(Branch branch, String id, int ranks, float... perRank) {
        Skill skill = new Skill(branch, id, ranks, perRank);
        ALL.add(skill);
        BY_ID.put(id, skill);
        return skill;
    }

    /** One of the ways: it has as many ranks as numbers are given, one without any. */
    private static Skill way(Branch branch, String id, float... values) {
        Skill skill = skill(branch, id, Math.max(1, values.length), values);
        return values.length == 0 ? skill : skill.table(values).only();
    }

    private int numbers;

    /** The text shows one number, however many ranks there are. */
    private Skill only() {
        this.numbers = 1;
        return this;
    }

    private Skill also(float... values) {
        this.also = values;
        this.numbers = 2;
        return this;
    }

    private Skill gives(String attribute, double amount, Operation operation) {
        this.bonuses.add(new Bonus(Identifier.parse(attribute), amount, operation));
        return this;
    }

    @Nullable
    public static Skill byId(String id) {
        return BY_ID.get(id);
    }

    public Slot place() {
        return SLOTS[this.branch.ordinal() % 2][this.slot];
    }

    /** The last of the trunk or of a way: it asks for {@link #CAPSTONE_POINTS} in its path. */
    public boolean isCapstone() {
        return this.slot == LAST || this.slot == LEFT_LAST || this.slot == RIGHT_LAST;
    }

    /** Drawn larger, and with a sound of its own. */
    public boolean isGreat() {
        return this.isCapstone() || this.slot == BEYOND;
    }

    /** 0 for the trunk, -1 and 1 for the ways to the left and to the right. */
    public int side() {
        return this.slot <= RIGHT_DOOR || this.slot >= BRIDGE ? 0 : this.slot <= LEFT_LAST ? -1 : 1;
    }

    /** Any of these is enough. A bridge is reached from both of its ends, and leads to both. */
    public List<Skill> needs() {
        List<Skill> path = this.branch.skills(), needs = new ArrayList<>();
        for (int slot : this.place().needs()) needs.add(path.get(slot));
        if (this.slot == BRIDGE) needs.add(this.branch.next(1).skills().get(LEFT_DOOR));
        if (this.slot == RIGHT_DOOR) needs.add(path.get(BRIDGE));
        if (this.slot == LEFT_DOOR) needs.add(this.branch.next(-1).skills().get(BRIDGE));
        return needs;
    }

    public int rank(Player player) {
        return this.branch.exists() ? player.getData(DragonSkills.DATA).rank(this) : 0;
    }

    public boolean has(Player player) {
        return this.rank(player) > 0;
    }

    /** What the skill gives at the rank of the player, as shown in its text; 0 without it. */
    public float value(Player player) {
        return this.at(this.rank(player));
    }

    public float at(int rank) {
        return rank <= 0 || this.perRank.length == 0 ? 0 : this.table[Math.min(rank, this.table.length) - 1];
    }

    /** How many times the first rank the others are worth: for everything that is not the first number. */
    public float times(int rank) {
        return rank <= 0 ? 0 : this.perRank.length == 0 ? 1 : this.at(rank) / this.perRank[0];
    }

    /** a number of the text that is not the first one */
    private float further(int i, int rank) {
        if (this.also != null) return this.also[Math.clamp(rank, 1, this.also.length) - 1];
        return this.even ? this.perRank[i] * rank : rounded(this.perRank[i], this.times(rank));
    }

    /** The second number of the text, out of a hundred. */
    public float second(Player player) {
        int rank = this.rank(player);
        return rank == 0 ? 0 : this.further(1, rank) / 100;
    }

    /** {@link #value} out of a hundred: 15 is 0.15 */
    public float percent(Player player) {
        return this.value(player) / 100;
    }

    public boolean roll(Player player) {
        float chance = this.percent(player);
        return chance > 0 && player.getRandom().nextFloat() < chance;
    }

    public MutableComponent title() {
        return Component.translatable("skill." + DragonSkills.ID + "." + this.id);
    }

    public MutableComponent describe(int rank) {
        Object[] values = new Object[this.numbers > 0 ? this.numbers : this.perRank.length];
        for (int i = 0; i < values.length; i++) {
            int kept = i - (values.length - this.keeps.length);
            float value = kept >= 0 ? this.keeps[kept] : i == 0 ? this.at(rank) : this.further(i, rank);
            values[i] = value == Math.round(value) ? String.valueOf(Math.round(value)) : String.valueOf(value);
        }
        // the only one with a key of its own says which one that is, also when somebody has changed it
        if (this == DASH) {
            values = java.util.Arrays.copyOf(values, values.length + 1);
            values[values.length - 1] = Component.keybind("key." + DragonSkills.ID + ".dash");
        }
        return Component.translatable("skill." + DragonSkills.ID + "." + this.id + ".desc", values);
    }

    public Identifier icon() {
        return DragonSkills.id("textures/gui/skill/" + this.id + ".png");
    }
}
