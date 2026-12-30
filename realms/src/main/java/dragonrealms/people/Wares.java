package dragonrealms.people;

import dragonheroes.Dealings;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonrealms.friends.Purse;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realms;
import dragonrealms.realm.Realms.Standing;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What people carry in their pockets and what lies in their shops: another choice every morning. What they buy is for {@link Till} to say. */
public final class Wares {
    /** what an emerald is worth, as for the clergy */
    public static final int RUNES = 25;
    private static final boolean SCROLLS = ModList.get().isLoaded("dragon_grimoires");

    /**
     * One thing of a trade.
     *
     * @param thing  as in {@link Growth#thing}; also potion:name and scroll:level
     * @param price  in emeralds
     * @param regard what the place must think of the player at least
     * @param sure   there every day: written with a + before it
     */
    private record Good(String thing, int price, int regard, boolean sure) {
    }

    private static final Map<Job, List<Good>> SELLS = new EnumMap<>(Job.class);

    private Wares() {
    }

    /** "thing@price" or "thing@price!regard" */
    private static List<Good> goods(String all) {
        List<Good> list = new ArrayList<>();
        for (String one : all.trim().split("\\s+")) {
            int at = one.lastIndexOf('@'), bang = one.indexOf('!', at);
            boolean sure = one.charAt(0) == '+';
            list.add(new Good(one.substring(sure ? 1 : 0, at), Integer.parseInt(bang < 0 ? one.substring(at + 1) : one.substring(at + 1, bang)), bang < 0 ? -29 : Integer.parseInt(one.substring(bang + 1)), sure));
        }
        return list;
    }

    static {
        SELLS.put(Job.FARMER, goods("bread*6@1 carrot*12@1 potato*12@1 beetroot*10@1 apple*8@1 wheat*16@1 pumpkin*4@1 melon_slice*14@1 egg*8@1 milk_bucket@2 hay_block*4@2 honey_bottle*2@1 golden_carrot*4@4!15 dragon_packs:herbalist_basket@14!10"));
        SELLS.put(Job.COOK, goods("dragon_realms:mug*2@1 cooked_beef*6@2 cooked_chicken*7@2 cooked_porkchop*6@2 cooked_mutton*7@2 baked_potato*10@1 pumpkin_pie*5@2 cookie*12@1 rabbit_stew@2 mushroom_stew@1 cake@3 iceandfire:fire_stew@5!10 iceandfire:frost_stew@5!10 iceandfire:lightning_stew@5!10 iceandfire:cooked_rice_with_fire_dragon_meat@6!20 iceandfire:ambrosia@38!40 golden_apple@9!10"));
        SELLS.put(Job.MERCHANT, goods("+dragon_grimoires:arcane_ink*3@3 compass@3 clock@4 spyglass@5 saddle@6 name_tag@7 lantern*4@2 ender_pearl*2@5 iceandfire:bestiary@6 iceandfire:earplugs@4 iceandfire:blindfold@4 dragon_packs:satchel@14 dragon_packs:explorer_pack@40!15 dragon_packs:torch_keeper@18!10 dragon_dungeons:escape_rope*2@6 dragon_dungeons:dungeon_seeker@20 dragon_heroes:golden_rune_1@8 dragon_heroes:golden_rune_2@24!20 dragon_relics:lucky_die@34!20 dragon_relics:magnet_ring@30!20 dragon_relics:hourglass@42!35 iceandfire:sapphire_gem@7 iceandfire:amythest_gem@7 iceandfire:dragon_seeker@26!10"));
        SELLS.put(Job.SMITH, goods("iron_sword@4 iron_axe@4 shield@3 dragon_arsenal:iron_tower@9 dragon_arsenal:iron_buckler@5 dragon_arsenal:copper_buckler@3 dragon_arsenal:scout_helmet@6 dragon_arsenal:scout_chestplate@8 dragon_arsenal:scout_leggings@7 dragon_arsenal:scout_boots@6 iron_helmet@4 iron_chestplate@7 iron_leggings@6 iron_boots@4 chainmail_chestplate@5 dragon_realms:smith_hammer@6 spartan_weaponry_unofficial:iron_dagger@4 spartan_weaponry_unofficial:iron_longsword@7 spartan_weaponry_unofficial:iron_rapier@6 spartan_weaponry_unofficial:iron_warhammer@8 spartan_weaponry_unofficial:iron_halberd@9 spartan_weaponry_unofficial:iron_greatsword@10!5 iceandfire:silver_sword@8 iceandfire:silver_pickaxe@8 diamond_sword@18!10 diamond_chestplate@30!20 dragon_arsenal:diamond_buckler@20!15 iceandfire:dragonbone_sword@55!45"));
        SELLS.put(Job.MINER, goods("coal*18@1 iron_ingot*5@3 copper_ingot*16@2 gold_ingot*3@4 lapis_lazuli*12@2 redstone*18@2 quartz*14@2 torch*40@1 obsidian*4@3 iron_pickaxe@4 tnt*2@4 iceandfire:silver_ingot*3@3 iceandfire:sapphire_gem@7!5 diamond@8!10 dragon_relics:miner_lamp@32!20 diamond_pickaxe@22!20"));
        SELLS.put(Job.MAGE, goods("scroll:1@7 scroll:1@7 scroll:1@7 scroll:2@16!10 scroll:2@16!15 scroll:3@34!40 dragon_arsenal:copper_ward@7 dragon_grimoires:blank_scroll*3@3 +dragon_grimoires:arcane_ink*3@2 dragon_grimoires:apprentice_wand@10 dragon_grimoires:novice_grimoire@9 dragon_grimoires:apprentice_robe@8 dragon_grimoires:apprentice_hat@6 dragon_arsenal:apprentice_ward@9 dragon_arsenal:sorcerer_helmet@34!20 dragon_arsenal:sorcerer_chestplate@38!20 dragon_grimoires:arcane_gem@14!10 experience_bottle*4@4 potion:healing@4 potion:swiftness@4 potion:fire_resistance@5 potion:night_vision@4 potion:invisibility@8!10 ender_pearl*2@4 dragon_relics:mana_ring@36!30"));
        SELLS.put(Job.TAMER, goods("lead*2@1 saddle@6 name_tag@6 bone*14@1 hay_block*4@2 leather_horse_armor@4 iron_horse_armor@8 iceandfire:dragon_stick@6 iceandfire:dragon_meal*2@6 iceandfire:dragon_horn@12!10 iceandfire:dragon_flute@14!15 iceandfire:amphithere_feather@8 iceandfire:hippogryph_egg@36!30 dragon_relics:dragon_whistle@44!40 dragon_packs:feeder@20!15"));
        SELLS.put(Job.HUNTER, goods("arrow*24@2 bow@3 dragon_arsenal:leather_archer_helmet@3 dragon_arsenal:leather_archer_chestplate@4 dragon_arsenal:leather_archer_leggings@4 dragon_arsenal:leather_archer_boots@3 dragon_arsenal:iron_archer_helmet@7!8 dragon_arsenal:iron_archer_chestplate@10!8 dragon_arsenal:dried_leather*4@2 crossbow@4 leather*6@2 beef*6@1 rabbit*6@1 string*8@1 spectral_arrow*8@3 iceandfire:amphithere_arrow*6@5 iceandfire:sea_serpent_arrow*6@5!10 iceandfire:dragonbone_arrow*8@7!15 spartan_weaponry_unofficial:longbow_iron_strengthened@8 spartan_weaponry_unofficial:javelin_iron@6 dragon_packs:quiver_pack@16!5 iceandfire:dragon_seeker@26!10 dragon_relics:archer_bracelet@36!30"));
        SELLS.put(Job.PRIEST, goods("+dragon_grimoires:arcane_ink*3@3 candle*8@1 +book*2@2 lantern*3@2 honey_bottle*3@2 potion:healing@4 potion:regeneration@7 golden_apple@9 bell@14 glass*12@1"));
        SELLS.put(Job.BEGGAR, goods("string*4@1 bowl*3@1 flint*8@1 rabbit_foot@3 dragon_dungeons:escape_rope@5 potion:invisibility@9!-29 ender_pearl@4"));
    }

    /** Something with its price, for {@link Prices}. */
    record Priced(ItemStack stack, int price) {
    }

    static List<Priced> priced(String all) {
        return priced(goods(all));
    }

    private static List<Priced> priced(List<Good> goods) {
        Random dice = new Random(1);
        List<Priced> all = new ArrayList<>();
        for (Good g : goods) {
            ItemStack stack = stack(g, dice);
            if (!stack.isEmpty()) all.add(new Priced(stack, g.price));
        }
        return all;
    }

    /** All that can ever lie in a shop. */
    static List<Priced> everything() {
        List<Priced> all = new ArrayList<>();
        for (List<Good> goods : SELLS.values()) all.addAll(priced(goods));
        all.addAll(priced(RARE));
        all.addAll(priced(SHADY));
        return all;
    }

    /** How strong the spell on a scroll is, 0 for anything else. */
    static int scroll(ItemStack stack) {
        return SCROLLS ? Scrolls.level(stack) : 0;
    }

    /** what only those carry who come from far away */
    private static final List<Good> RARE = goods("+dragon_grimoires:arcane_ink*4@3 dragon_heroes:golden_rune_2@20 dragon_heroes:golden_rune_3@48 dragon_relics:lucky_die@30 dragon_relics:magnet_ring@26 dragon_relics:hourglass@38 dragon_relics:mana_ring@32 dragon_relics:archer_bracelet@32 dragon_relics:miner_lamp@28 dragon_relics:dragon_whistle@40 dragon_packs:satchel@12 dragon_packs:explorer_pack@34 iceandfire:dragon_seeker@22 iceandfire:hippogryph_egg@32 iceandfire:dragon_horn@11 iceandfire:dragonbone*4@14 iceandfire:manuscript*2@4 dragon_dungeons:dungeon_seeker@18 dragon_dungeons:escape_rope*3@7 golden_apple*2@14 ender_pearl*4@8 scroll:2@14 scroll:3@30 name_tag@6 saddle@5 spyglass@4 potion:invisibility@7 potion:strength@6");

    /** what one needs for work by night */
    private static final List<Good> SHADY = goods("+potion:invisibility@7 +ender_pearl*3@6 dragon_dungeons:escape_rope*2@5 spartan_weaponry_unofficial:iron_dagger@4 spartan_weaponry_unofficial:diamond_dagger|spartan_weaponry_unofficial:dagger_diamond@16 string*8@1 tnt*2@4 potion:swiftness@4 potion:night_vision@4 dragon_relics:lucky_die@28 name_tag@5 rabbit_foot@3 dragon_heroes:golden_rune_2@20 leather_boots@2 arrow*24@2 spyglass@4");

    /** What each trade lives from, to know whether there is enough of it. */
    static Livelihood kind(Job job) {
        return switch (job) {
            case FARMER, COOK, BEGGAR -> Livelihood.FARMING;
            case SMITH, GUARD, KNIGHT -> Livelihood.ARMS;
            case MINER -> Livelihood.MINING;
            case MAGE -> Livelihood.ARCANE;
            case TAMER -> Livelihood.HERDING;
            case HUNTER -> Livelihood.HUNTING;
            case PRIEST -> Livelihood.HOLY;
            case MERCHANT, LORD -> Livelihood.TRADE;
        };
    }

    /** and the other way round */
    private static Job trade(Livelihood of) {
        return switch (of) {
            case FARMING -> Job.FARMER;
            case HERDING -> Job.TAMER;
            case MINING -> Job.MINER;
            case ARMS, CRAFT -> Job.SMITH;
            case HUNTING, LUMBER -> Job.HUNTER;
            case HOLY -> Job.PRIEST;
            case ARCANE -> Job.MAGE;
            case TRADE -> Job.MERCHANT;
        };
    }

    // ---- goods

    private static ItemStack stack(Good good, Random dice) {
        String thing = good.thing;
        if (thing.startsWith("potion:")) {
            var potion = BuiltInRegistries.POTION.get(Identifier.withDefaultNamespace(thing.substring(7)));
            return potion.isEmpty() ? ItemStack.EMPTY : PotionContents.createItemStack(Items.POTION, (Holder<Potion>) potion.get());
        }
        if (thing.startsWith("scroll:")) return SCROLLS ? Scrolls.any(Integer.parseInt(thing.substring(7)), dice) : ItemStack.EMPTY;
        return Growth.thing(thing);
    }

    /** Apart, so that it is only loaded with Dragon Grimoires. */
    private static final class Scrolls {
        static int level(ItemStack stack) {
            var written = dragongrimoires.item.ScrollItem.read(stack);
            return written == null ? 0 : written.level();
        }

        static ItemStack any(int level, Random dice) {
            var all = dragongrimoires.spell.Spells.all().stream().filter(s -> dragongrimoires.spell.Spells.common(s) && (level > 1 || s.mana < 50)).toList();
            return all.isEmpty() ? ItemStack.EMPTY : dragongrimoires.item.ScrollItem.of(new dragongrimoires.spell.Inscription(all.get(dice.nextInt(all.size())).id, level, List.of()));
        }
    }

    static long day(Citizen who) {
        return Math.floorDiv(((ServerLevel) who.level()).getDefaultClockTime() + 1000, 24000L);
    }

    /** Beggars and people without an hour only do business after dark. */
    static boolean night(Citizen who) {
        int hour = Routine.hour((ServerLevel) who.level());
        return hour > 12800 && hour < 23200;
    }

    /** Whether they buy or sell anything at all. */
    static boolean trades(ServerPlayer player, Citizen who) {
        if (who.bonded() || who.isCaptive() || who.outlaw() || who.guise().age().child()) return false;
        if (who.role().equals("master") || who.role().equals("rogue") || who.role().equals("refugee") || who.role().equals("envoy") || who.role().equals("kin") || who.role().equals("soldier") || who.role().equals("ward")) return false;
        return sells(who) || Till.buys(who);
    }

    /** Whether they have anything to sell themselves. */
    static boolean sells(Citizen who) {
        return !shop(who).isEmpty();
    }

    private static List<Good> shop(Citizen who) {
        return who.role().equals("peddler") ? RARE : who.role().equals("fence") ? SHADY : who.cargo != null ? SELLS.getOrDefault(trade(who.cargo), List.of()) : SELLS.getOrDefault(who.job(), List.of());
    }

    /** How much there is here of what they deal with: 0 nothing, 50 as anywhere, 100 more than enough. */
    static int stock(Citizen who) {
        return who.cargo != null ? 95 : who.town() == null ? 50 : who.town().fortune().stock(kind(who.job()));
    }

    private static List<Window.Ware> list(ServerPlayer player, Citizen who, List<Integer> slots) {
        long day = day(who);
        Random dice = new Random(who.guise().seed() * 31 + day * 0x9E3779B97F4A7C15L);
        List<Integer> sold = sold(who, day);
        int regard = regard(player, who);
        // who is not wanted pays for it, but nobody goes hungry
        float cheap = regard <= -30 ? 1.6F : 1 - regard * 0.0028F;
        Hero hero = Hero.of(player);
        if (hero.born() && hero.look().race() == who.race()) cheap *= 0.94F;
        if (Chat.haggled(player, who)) cheap *= 0.88F;
        // on the day of the market everybody wants to sell
        if (who.town() != null && who.town().market()) cheap *= 0.92F;
        cheap *= dragonrealms.bond.Friendship.discount(player, who);
        // what the place has plenty of is cheap, and what it is waiting for is not
        int stock = stock(who);
        cheap *= stock < 20 ? 1.35F : stock < 35 ? 1.15F : stock > 85 ? 0.86F : stock > 70 ? 0.94F : 1;
        List<Window.Ware> all = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        List<Good> sells = shop(who);
        for (int i = 0; i < sells.size(); i++) order.add(i);
        Collections.shuffle(order, dice);
        int most = who.job() == Job.BEGGAR ? 4 : who.guise().kind() == Kind.HAMLET ? 7 : who.guise().kind() == Kind.TOWN || who.guise().kind() == Kind.BIG_HAMLET ? 9 : 11;
        // half empty shelves, or full ones
        if (who.job() != Job.BEGGAR) most += stock < 20 ? -4 : stock < 35 ? -2 : stock > 85 ? 2 : 0;
        List<Integer> chosen = new ArrayList<>();
        for (int i : order) if (sells.get(i).sure && !stack(sells.get(i), dice).isEmpty()) chosen.add(i);
        for (int i : order) if (chosen.size() < most && !chosen.contains(i) && sells.get(i).regard <= regard && !stack(sells.get(i), dice).isEmpty()) chosen.add(i);
        Collections.sort(chosen);
        for (int i : chosen) {
            Good good = sells.get(i);
            // the same all day long, whatever else is on the shelf
            Random own = new Random(who.guise().seed() ^ day * 6364136223846793005L + i * 2654435761L);
            int left = (good.price > 12 ? 1 : Math.max(1, 3 + own.nextInt(4) - (stock < 20 ? 3 : stock < 35 ? 1 : 0))) - at(sold, i);
            all.add(new Window.Ware(stack(good, own), Math.max(Prices.least(good.price), Dealings.price(player, Math.max(1, Math.round(good.price * cheap)))), Math.max(0, left)));
            slots.add(i);
        }
        return all;
    }

    private static List<Integer> sold(Citizen who, long day) {
        if (who.town() == null || who.spot == null) return who.sold;
        Lives lives = Lives.of((ServerLevel) who.level());
        Lives.Life life = lives.at(who.spot);
        if (life.day != day) {
            life.day = day;
            life.sold = new ArrayList<>();
            lives.setDirty();
        }
        return life.sold;
    }

    private static int at(List<Integer> sold, int slot) {
        return slot < sold.size() ? sold.get(slot) : 0;
    }

    /** Some of what stands on the shelf today, to be taken by whoever may. */
    static List<ItemStack> shelf(Citizen who, int most) {
        List<ItemStack> all = new ArrayList<>();
        Random dice = new Random(who.guise().seed() * 31 + day(who));
        List<Good> goods = new ArrayList<>(SELLS.getOrDefault(who.job(), List.of()));
        Collections.shuffle(goods, dice);
        for (Good good : goods) {
            ItemStack stack = good.price <= 14 ? stack(good, dice) : ItemStack.EMPTY;
            if (!stack.isEmpty() && all.size() < most) all.add(stack);
        }
        return all;
    }

    /** Something out of the shop of a trade that is worth carrying away by night. */
    static ItemStack good(Job job, net.minecraft.util.RandomSource dice) {
        List<Good> goods = SELLS.getOrDefault(job, List.of()).stream().filter(g -> g.price >= 5 && g.price <= 32).toList();
        for (int i = 0; i < 12 && !goods.isEmpty(); i++) {
            ItemStack stack = stack(goods.get(dice.nextInt(goods.size())), new Random(dice.nextLong()));
            if (!stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    // ---- the shop

    /** All that there is to know at a counter now. From here on this player hears of whatever changes there. */
    static void show(ServerPlayer player, Citizen who) {
        who.shoppers.add(player);
        PacketDistributor.sendToPlayer(player, new Window.Shop(who.getId(), list(player, who, new ArrayList<>()), RUNES, Till.buys(who), Till.offers(player, who), Till.past(player, who), Till.left(who), Till.change(player)));
    }

    /** Whoever comes while somebody else speaks with them need not wait to buy something. */
    static void beside(ServerPlayer player, Citizen who) {
        show(player, who);
    }

    /** One has gone from the counter. */
    static void leaves(ServerPlayer player, Citizen who) {
        who.shoppers.remove(player);
    }

    /** They leave the counter: the windows of all who are there go. */
    static void closes(Citizen who) {
        for (ServerPlayer p : who.shoppers) if (p != who.visitor && !p.hasDisconnected()) PacketDistributor.sendToPlayer(p, new Window.Shut(who.getId()));
        who.shoppers.clear();
    }

    /** What one has bought is not there for the other one any more. */
    static void changed(Citizen who) {
        who.shoppers.removeIf(p -> p.hasDisconnected() || !p.isAlive() || p.level() != who.level() || p.distanceToSqr(who) > 100);
        for (ServerPlayer p : List.copyOf(who.shoppers)) show(p, who);
    }

    /** @param stack what the player saw there, in case that it has changed */
    static void deal(ServerPlayer player, Citizen who, int index, ItemStack stack, boolean runes) {
        if (!trades(player, who)) return;
        List<Integer> slots = new ArrayList<>();
        List<Window.Ware> all = list(player, who, slots);
        if (index < 0 || index >= all.size() || !ItemStack.isSameItemSameComponents(all.get(index).stack(), stack) || all.get(index).left() <= 0) {
            show(player, who);
            return;
        }
        Window.Ware ware = all.get(index);
        // nothing that has been paid for lies about on the ground
        if (!Purse.fits(Purse.copy(player), List.of(ware.stack().copy()))) {
            show(player, who);
            return;
        }
        if (runes ? !payRunes(player, ware.price() * RUNES) : !pay(player, ware.price())) return;
        give(player, ware.stack().copy());
        thank(player, who, ware.price());
        boolean uncounted = !runes && Dealings.bought(player, ware.stack(), ware.price());
        if (!runes) Till.earns(who, ware.price());
        done(player, who, ware.price());
        if (!uncounted) {
            int slot = slots.get(index);
            List<Integer> sold = sold(who, day(who));
            while (sold.size() <= slot) sold.add(0);
            sold.set(slot, sold.get(slot) + 1);
            if (who.spot != null) Lives.of((ServerLevel) who.level()).setDirty();
        }
        changed(who);
    }

    /** What follows from any deal at a counter. */
    static void done(ServerPlayer player, Citizen who, int emeralds) {
        Dealings.dealt(player, emeralds);
        dragonrealms.saga.Sagas.practise(who, dragonrealms.saga.Craft.TRADE, Math.min(12, 2 + emeralds * 0.4F));
        player.level().playSound(null, who, SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.NEUTRAL, 0.5F, 1.7F);
    }

    /** Who spends money is seen with better eyes, up to a point. */
    private static void thank(ServerPlayer player, Citizen who, int spent) {
        if (who.realm() == null || who.getRandom().nextInt(12) >= spent) return;
        Realms realms = Realms.of(player.level());
        Standing s = realms.standing(who.realm(), player);
        if (s.regard() < 40) realms.set(who.realm(), player, s.withRegard(s.regard() + 1));
    }

    /** Into the bag; what does not fit lies at the feet of the player, and nobody else can take it. */
    static void give(ServerPlayer player, ItemStack stack) {
        while (!stack.isEmpty()) Purse.put(player, stack.split(stack.getMaxStackSize()));
    }

    public static boolean pay(ServerPlayer player, int emeralds) {
        if (player.isCreative()) return true;
        if (player.getInventory().countItem(Items.EMERALD) < emeralds) return false;
        player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), false, emeralds, player.inventoryMenu.getCraftSlots());
        return true;
    }

    static boolean payRunes(ServerPlayer player, int runes) {
        if (player.isCreative()) return true;
        Hero hero = Hero.of(player);
        if (!hero.born() || hero.runes() < runes) return false;
        Growth.set(player, hero.withRunes(hero.runes() - runes));
        return true;
    }

    static int regard(ServerPlayer player, Citizen who) {
        return who.realm() == null ? 0 : Realms.of((ServerLevel) who.level()).standing(who.realm(), player).regard();
    }

    // ---- pockets

    private static final Map<Job, String> CARRIED = new EnumMap<>(Map.of(Job.FARMER, "wheat_seeds*6 carrot*2 apple bread string*2", Job.COOK, "cookie*3 cooked_beef sugar*2 glass_bottle", Job.MERCHANT, "gold_nugget*7 paper*2 compass lapis_lazuli*3 iceandfire:sapphire_gem gold_ingot",
            Job.SMITH, "iron_nugget*8 coal*3 iron_ingot flint", Job.MINER, "coal*4 raw_iron*2 gold_nugget*4 amethyst_shard*2 torch*4", Job.MAGE, "dragon_grimoires:arcane_ink amethyst_shard*3 glowstone_dust*3 paper*2 experience_bottle ender_pearl", Job.TAMER, "bone*3 lead feather*3 leather iceandfire:sickly_dragon_meal",
            Job.HUNTER, "arrow*6 string*3 leather rabbit_hide*2 feather*2", Job.PRIEST, "candle*2 book gold_nugget*3 honey_bottle", Job.LORD, "gold_ingot*2 iceandfire:amythest_gem diamond dragon_heroes:golden_rune_1 gold_nugget*9"));

    /** A few coins, more in some pockets than in others, and things of the trade. */
    static List<ItemStack> pockets(Citizen who, long day) {
        Random dice = new Random(who.guise().seed() * 131 + day);
        List<ItemStack> all = new ArrayList<>();
        int coins = switch (who.job()) {
            case MERCHANT -> 3 + dice.nextInt(6);
            case LORD -> 6 + dice.nextInt(8);
            case BEGGAR -> dice.nextInt(2);
            case MAGE, SMITH, COOK, KNIGHT -> 2 + dice.nextInt(4);
            default -> dice.nextInt(4);
        };
        if (coins > 0) all.add(new ItemStack(Items.EMERALD, coins));
        String[] things = CARRIED.getOrDefault(who.job(), "bread string*2 gold_nugget*2 flint").split(" ");
        for (int i = 0, n = 1 + dice.nextInt(3); i < n; i++) {
            ItemStack stack = Growth.thing(things[dice.nextInt(things.length)]);
            if (stack.isEmpty() || all.stream().anyMatch(s -> s.is(stack.getItem()))) continue;
            if (stack.getCount() > 1) stack.setCount(1 + dice.nextInt(stack.getCount()));
            all.add(stack);
        }
        return all;
    }
}
