package dragonrealms.bond;

import dragonheroes.Race;
import dragonrealms.crime.Worth;
import dragonrealms.people.Guise;
import dragonrealms.people.Trait;
import dragonrealms.realm.Job;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What somebody likes to be given: something of the trade, something of the lineage and something of their own character; and what makes them pull a face. */
final class Tastes {
    enum Verdict {LOVES, LIKES, FINE, HATES}

    private static final Map<Job, String> TRADE = new EnumMap<>(Job.class);
    private static final Map<Race, String> BLOOD = new EnumMap<>(Race.class), AWFUL = new EnumMap<>(Race.class);
    private static final Map<Trait, String> HEART = new EnumMap<>(Trait.class);

    static {
        TRADE.put(Job.FARMER, "golden_carrot cake iron_hoe diamond_hoe bone_block");
        TRADE.put(Job.COOK, "sugar honey_bottle cake golden_apple iceandfire:ambrosia");
        TRADE.put(Job.MERCHANT, "diamond gold_ingot clock spyglass iceandfire:sapphire_gem");
        TRADE.put(Job.SMITH, "iceandfire:dragonbone netherite_scrap iron_block iceandfire:silver_ingot lava_bucket");
        TRADE.put(Job.MINER, "diamond lantern raw_gold_block coal_block tnt");
        TRADE.put(Job.MAGE, "enchanted_book dragon_grimoires:arcane_ink amethyst_cluster dragon_grimoires:arcane_gem ender_pearl");
        TRADE.put(Job.TAMER, "saddle name_tag bone lead iceandfire:dragon_horn");
        TRADE.put(Job.HUNTER, "bow spectral_arrow rabbit_foot crossbow iceandfire:troll_tusk");
        TRADE.put(Job.PRIEST, "candle bell book golden_apple glow_ink_sac");
        TRADE.put(Job.LORD, "golden_apple diamond emerald_block iceandfire:amethyst_gem clock");
        TRADE.put(Job.BEGGAR, "bread cooked_beef golden_apple leather_boots white_wool");
        TRADE.put(Job.GUARD, "dragon_realms:mug cooked_beef diamond_sword iron_sword shield");
        TRADE.put(Job.KNIGHT, "diamond_sword golden_apple shield");
        BLOOD.put(Race.HUMAN, "cake pumpkin_pie book");
        BLOOD.put(Race.ELF, "honey_bottle glow_berries lily_of_the_valley");
        BLOOD.put(Race.DWARF, "dragon_realms:mug gold_ingot copper_ingot");
        BLOOD.put(Race.ORC, "cooked_beef bone cooked_porkchop");
        BLOOD.put(Race.DRAGONBORN, "blaze_powder gold_ingot fire_charge");
        BLOOD.put(Race.FELINE, "salmon cod milk_bucket string");
        BLOOD.put(Race.LYCAN, "beef bone rabbit");
        BLOOD.put(Race.TIEFLING, "blaze_rod redstone nether_wart");
        BLOOD.put(Race.TRITON, "nautilus_shell sea_pickle tropical_fish");
        BLOOD.put(Race.FAE, "sugar glowstone_dust cherry_leaves pink_petals");
        BLOOD.put(Race.REVENANT, "soul_lantern candle wither_rose");
        BLOOD.put(Race.STONEKIN, "amethyst_shard quartz clay_ball");
        AWFUL.put(Race.HUMAN, "slime_ball gunpowder");
        AWFUL.put(Race.ELF, "charcoal iron_axe");
        AWFUL.put(Race.DWARF, "water_bucket kelp");
        AWFUL.put(Race.ORC, "dandelion beetroot");
        AWFUL.put(Race.DRAGONBORN, "snowball ice");
        AWFUL.put(Race.FELINE, "water_bucket lemon sponge");
        AWFUL.put(Race.LYCAN, "iceandfire:silver_ingot iceandfire:silver_nugget");
        AWFUL.put(Race.TIEFLING, "water_bucket snowball");
        AWFUL.put(Race.TRITON, "dead_bush magma_cream sand");
        AWFUL.put(Race.FAE, "iron_ingot iron_nugget");
        AWFUL.put(Race.REVENANT, "glistering_melon_slice sunflower");
        AWFUL.put(Race.STONEKIN, "gravel tnt iron_pickaxe");
        HEART.put(Trait.BRAVE, "iron_sword trident");
        HEART.put(Trait.SHY, "book azure_bluet");
        HEART.put(Trait.GREEDY, "emerald gold_ingot");
        HEART.put(Trait.KIND, "poppy oxeye_daisy");
        HEART.put(Trait.HONEST, "bread white_tulip");
        HEART.put(Trait.GOSSIP, "paper writable_book");
        HEART.put(Trait.SUSPICIOUS, "iron_door shield");
        HEART.put(Trait.CURIOUS, "compass map spyglass");
        HEART.put(Trait.CHEERFUL, "cookie cake music_disc_cat");
        HEART.put(Trait.GRUMPY, "dragon_realms:mug pumpkin_pie");
        HEART.put(Trait.PIOUS, "candle bell");
        HEART.put(Trait.LAZY, "white_wool white_bed");
    }

    private Tastes() {
    }

    private static List<String> ids(String all) {
        List<String> out = new ArrayList<>();
        for (String one : all.split(" ")) {
            Identifier id = Identifier.parse(one);
            if (BuiltInRegistries.ITEM.get(id).isPresent()) out.add(id.toString());
        }
        return out;
    }

    /** Two of the trade, two of the blood and one of each trait: always the same ones for the same person. */
    static Set<String> loved(Guise who) {
        Set<String> all = new LinkedHashSet<>();
        List<String> trade = ids(TRADE.get(who.job())), blood = ids(BLOOD.get(who.race()));
        for (int i = 0; i < 2 && !trade.isEmpty(); i++) all.add(trade.remove(who.dice(80 + i) % trade.size()));
        for (int i = 0; i < 2 && !blood.isEmpty(); i++) all.add(blood.remove(who.dice(82 + i) % blood.size()));
        if (who.other() != who.race()) all.addAll(ids(BLOOD.get(who.other())));
        for (Trait t : Trait.of(who)) {
            List<String> heart = ids(HEART.get(t));
            if (!heart.isEmpty()) all.add(heart.get(who.dice(84) % heart.size()));
        }
        return all;
    }

    static Set<String> hated(Guise who) {
        Set<String> all = new LinkedHashSet<>(ids(AWFUL.get(who.race())));
        all.removeAll(loved(who));
        return all;
    }

    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static Verdict of(Guise who, ItemStack stack) {
        String id = id(stack);
        if (loved(who).contains(id)) return Verdict.LOVES;
        if (hated(who).contains(id) || Chores.awful(stack) && !stack.is(Items.GOLDEN_APPLE) && !stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.DIRT) || stack.is(Items.COBBLESTONE) || stack.is(Items.DEAD_BUSH)) return Verdict.HATES;
        if (stack.is(BlockItemTags.FLOWERS.item()) || stack.has(DataComponents.FOOD) || Worth.of(stack.copyWithCount(1)) >= 1) return Verdict.LIKES;
        return Verdict.FINE;
    }
}
