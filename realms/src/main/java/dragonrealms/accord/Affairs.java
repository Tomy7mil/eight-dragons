package dragonrealms.accord;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Accords.State;
import dragonrealms.accord.Fortunes.Fortune;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Errands;
import dragonrealms.crime.Law;
import dragonrealms.people.Arrivals;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Fray;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Skill;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Wit;
import dragonrealms.realm.Job;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What a player can do between places: bring what is missing, carry a peace from one to the other, choose a side, look after a caravan or take something through that nobody should see. */
public final class Affairs {
    private static final String MENU = "affairs";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);
    /** A peace that one of the two has signed. */
    public static final DeferredItem<Item> TREATY = ITEMS.registerItem("treaty", Item::new, p -> p.stacksTo(1));
    /** how much of what is missing somebody brings at once, by what it is */
    private static final int SHARE = 34;
    /** what a player has tried, and on which day; and how often it did not work */
    private static final Map<String, Integer> TRIED = new HashMap<>(), FAILED = new HashMap<>();

    private Affairs() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    static void clear() {
        TRIED.clear();
        FAILED.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("affair." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(Citizen who, String key, Object... with) {
        String k = "affair." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    private static Identifier id(String path) {
        return DragonRealms.id("affair/" + path);
    }

    private static int regard(ServerPlayer player, Realm realm) {
        return Realms.of(player.level()).standing(realm, player).regard();
    }

    // ---- who decides here

    /** the first one of these that there is in a place speaks for it */
    public static final List<Job> KEEPERS = List.of(Job.LORD, Job.PRIEST, Job.COOK, Job.MERCHANT);

    /** Whoever rules; in small places the priest or whoever keeps the tavern. */
    public static boolean speaks(Citizen who) {
        if (who.town() == null || who.bonded() || !who.fair() || !who.role().isEmpty()) return false;
        for (Job job : KEEPERS) if (who.town().has(job)) return who.job() == job;
        return false;
    }

    /** The word for whoever that is, to send somebody there. */
    public static Component keeper(Citizen from) {
        for (Job job : KEEPERS) if (from.town() != null && from.town().has(job)) return text("keeper." + job.id());
        return text("keeper.lord");
    }

    public static void register() {
        // a peace that one carries, or things that a place waits for and one has: that is what one is here for
        Talk.menu(Topic.HELP, MENU, 30, text("menu"), (player, who) -> !speaks(who) ? -1 : options(player, who).stream().anyMatch(c -> c.open() && c.now() > 0) ? 91 : 54);
        Talk.options(MENU, 0, Affairs::options);
        Talk.opener(3, Affairs::visits);
        Talk.options(Topic.HELP, 4, Affairs::guests);
        Talk.options(Topic.TALK, 4, Affairs::strangers);
        Talk.options(Topic.GIVE, 0, Affairs::feeds);
    }

    private static List<Choice> options(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        Realm realm = who.realm();
        Fortunes fortunes = Fortunes.of(level);
        Fortune mine = realm == null ? null : fortunes.meet(realm, true);
        if (mine == null) return all;
        Accords accords = Accords.of(level);
        int regard = regard(player, realm);
        List<Fortune> close = fortunes.close(mine);
        // a peace that is brought
        ItemStack paper = treaty(player, realm);
        if (!paper.isEmpty()) {
            Fortune other = fortunes.at(BlockPos.of(tag(paper).getLongOr("from", 0)));
            if (other != null) {
                float odds = Math.clamp(odds(player, who, accords, mine, other) + 0.12F, 0.1F, 0.95F);
                boolean again = tried(player, "sign" + realm.centre());
                all.add(new Choice(id("sign"), text("sign", Heralds.name(other.realm)), again ? text("tomorrow") : Wit.odds(odds), !again, () -> sign(player, who, mine, other, odds)).now(90));
            }
        }
        // what is missing, two things at most
        for (int i = 0; i < 2; i++) {
            Livelihood need = mine.needs[i];
            if (mine.stock[i] > 72) continue;
            ItemStack thing = thing(need, realm, Heralds.day(level));
            int have = player.getInventory().countItem(thing.getItem());
            all.add(new Choice(id("aid/" + need.id()), text("aid", thing.getCount(), thing.getHoverName()), text(have >= thing.getCount() ? "aid.have" : "aid.less", have, thing.getCount()), have >= thing.getCount(), () -> aid(player, who, mine, need, thing)).now(90));
        }
        for (Fortune other : close) {
            State state = accords.state(realm, other.realm);
            if (state != State.WAR && state != State.RIVAL) continue;
            if (treaty(player, other.realm).isEmpty()) {
                float odds = odds(player, who, accords, mine, other);
                boolean again = tried(player, "peace" + realm.centre()), low = regard < 10;
                all.add(new Choice(id("peace/" + other.realm.centre().asLong()), text("peace", Heralds.name(other.realm)), low ? text("peace.low") : again ? text("tomorrow") : Wit.odds(odds), !again && !low, () -> peace(player, who, mine, other, odds)));
            }
            Accords.War war = accords.war(realm, other.realm);
            if (war != null && !Boolean.valueOf(Accords.first(realm, other.realm)).equals(war.sides.get(player.getUUID()))) all.add(new Choice(id("side/" + other.realm.centre().asLong()), text("side", Heralds.name(other.realm)), text("side.hint", Heralds.name(other.realm)), regard > -20, () -> {
                Wars.take(player, realm, other.realm);
                return Answer.say(any(who, "side.said", other.realm.name()));
            }));
        }
        Fortune to = errand(player, realm, close, accords, false);
        if (to != null && regard > -10) all.add(new Choice(id("caravan"), text("caravan"), text("caravan.hint", Heralds.name(to.realm)), true, () -> caravan(player, who, mine, to)));
        return all;
    }

    private static Component side(Realm from, Realm to) {
        int side = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(to.centre().getX() - from.centre().getX(), from.centre().getZ() - to.centre().getZ())) / 45), 8);
        return Component.translatable("people.dragon_realms.hint.side." + side);
    }

    private static int steps(Realm from, Realm to) {
        return Math.round((float) Math.hypot(to.centre().getX() - from.centre().getX(), to.centre().getZ() - from.centre().getZ()) / 50) * 50;
    }

    /** Whether this has been tried today. */
    private static boolean tried(ServerPlayer player, String what) {
        Integer day = TRIED.get(what + player.getUUID());
        return day != null && day == Heralds.day(player.level());
    }

    private static void tries(ServerPlayer player, String what) {
        TRIED.put(what + player.getUUID(), Heralds.day(player.level()));
    }

    // ---- bread and iron

    private static final Map<Livelihood, String[]> THINGS = Map.of(Livelihood.FARMING, new String[]{"bread*20", "potato*32", "wheat*40", "carrot*32"}, Livelihood.HERDING, new String[]{"cooked_beef*14", "leather*9", "white_wool*14"},
            Livelihood.LUMBER, new String[]{"oak_log*28", "spruce_log*28", "oak_planks*64", "stick*64"}, Livelihood.MINING, new String[]{"iron_ingot*10", "coal*40", "copper_ingot*24", "cobblestone*64"}, Livelihood.CRAFT, new String[]{"glass*28", "brick*40", "paper*28"},
            Livelihood.HUNTING, new String[]{"arrow*48", "leather*9", "string*20"}, Livelihood.HOLY, new String[]{"candle*10", "honey_bottle*6", "book*4"}, Livelihood.ARMS, new String[]{"iron_ingot*14", "arrow*64", "shield*2"},
            Livelihood.ARCANE, new String[]{"amethyst_shard*14", "redstone*28", "lapis_lazuli*20"}, Livelihood.TRADE, new String[]{"paper*28", "glass*28"});

    /** What a place asks for today, of the things that somebody can get by themselves. */
    static ItemStack thing(Livelihood need, Realm realm, int day) {
        String[] all = THINGS.get(need);
        return Growth.thing(all[(int) Math.floorMod(realm.seed() + day / 2, (long) all.length)]);
    }

    private static Answer aid(ServerPlayer player, Citizen who, Fortune mine, Livelihood need, ItemStack thing) {
        if (!take(player, thing)) return Answer.nothing();
        Courts.aid(player, mine.realm, need, SHARE);
        Law.regard(player, mine.realm, 7, 100);
        Minds.remember(player, who, Deed.HELPED);
        Law.pays(player, 2 + thing.getCount() / 14, 60);
        Chimes.tell(player, Chimes.TRUST_UP);
        Skill.teach(player, "help", 15);
        return Answer.say(any(who, "aid.thanks", thing.getHoverName(), mine.realm.name()));
    }

    private static boolean take(ServerPlayer player, ItemStack thing) {
        if (player.getInventory().countItem(thing.getItem()) < thing.getCount()) return false;
        player.getInventory().clearOrCountMatchingItems(s -> s.is(thing.getItem()), false, thing.getCount(), player.inventoryMenu.getCraftSlots());
        return true;
    }

    // ---- peace

    /** From one's own way with words, what they think of one, and how tired they are of it. */
    private static float odds(ServerPlayer player, Citizen who, Accords accords, Fortune mine, Fortune other) {
        Accords.War war = accords.war(mine.realm, other.realm);
        float tired = 0;
        if (war != null) {
            int score = Accords.first(mine.realm, other.realm) ? war.score : -war.score;
            tired = war.fights * 0.07F - score * 0.07F;
        }
        int failed = FAILED.getOrDefault("peace" + mine.realm.centre() + player.getUUID(), 0);
        return Math.clamp(Wit.persuade(player, who) - 0.14F + regard(player, mine.realm) * 0.003F + tired + failed * 0.12F, 0.08F, 0.92F);
    }

    private static Answer peace(ServerPlayer player, Citizen who, Fortune mine, Fortune other, float odds) {
        tries(player, "peace" + mine.realm.centre());
        String key = "peace" + mine.realm.centre() + player.getUUID();
        if (!Wit.roll(who, odds)) {
            FAILED.merge(key, 1, Integer::sum);
            return Answer.say(any(who, "peace.no", other.realm.name()));
        }
        FAILED.remove(key);
        ItemStack paper = new ItemStack(TREATY.get());
        CompoundTag tag = new CompoundTag();
        tag.putLong("from", mine.realm.centre().asLong());
        tag.putLong("to", other.realm.centre().asLong());
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        paper.set(DataComponents.LORE, new ItemLore(List.of(text("treaty.from", mine.realm.name()).withColor(0xC8B890), text("treaty.to", other.realm.name(), side(mine.realm, other.realm), steps(mine.realm, other.realm)).withColor(0xC8B890))));
        player.getInventory().placeItemBackInInventory(paper, Prediction.SERVER_ONLY);
        player.level().playSound(null, who, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1, 0.9F);
        Skill.teach(player, "talk", 12);
        return Answer.say(any(who, "peace.yes", other.realm.name()));
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /** A peace that is meant for that place, out of the pockets of this player. */
    private static ItemStack treaty(ServerPlayer player, Realm to) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(TREATY.get()) && tag(s).getLongOr("to", 0) == to.centre().asLong()) return s;
        }
        return ItemStack.EMPTY;
    }

    private static Answer sign(ServerPlayer player, Citizen who, Fortune mine, Fortune other, float odds) {
        tries(player, "sign" + mine.realm.centre());
        ServerLevel level = player.level();
        String key = "peace" + mine.realm.centre() + player.getUUID();
        ItemStack paper = treaty(player, mine.realm);
        if (paper.isEmpty()) return Answer.nothing();
        if (!Wit.roll(who, odds)) {
            FAILED.merge(key, 1, Integer::sum);
            return Answer.say(any(who, "sign.no", other.realm.name()));
        }
        FAILED.remove(key);
        paper.shrink(1);
        Accords accords = Accords.of(level);
        if (accords.war(mine.realm, other.realm) != null) Wars.peace(level, other, mine, Wars.Terms.MARKET, player);
        else Courts.happened(level, Fortunes.of(level), mine, other, Reason.TREATY, player.getGameProfile().name(), Heralds.day(level));
        Law.regard(player, mine.realm, 14, 100);
        Law.regard(player, other.realm, 14, 100);
        Law.pays(player, 16, 700);
        Minds.remember(player, who, Deed.HELPED);
        dragonheroes.Chronicle.learn(player, "treaty");
        dragonheroes.tale.Tales.did(player, "accord", 1);
        Skill.teach(player, "talk", 40);
        Chimes.tell(player, Chimes.CONQUEST);
        level.playSound(null, who, SoundEvents.BOOK_PAGE_TURN, SoundSource.NEUTRAL, 1, 1);
        return Answer.say(any(who, "sign.yes", other.realm.name()));
    }

    // ---- on the road

    /** Where a caravan would like to go with somebody at its side, or whom one could bring something in secret; or null. */
    @Nullable
    private static Fortune errand(ServerPlayer player, Realm realm, List<Fortune> close, Accords accords, boolean secret) {
        if (Errands.of(player).active().stream().anyMatch(e -> e.part("accord") != null && (e.kind().equals(Errand.ESCORT) || e.kind().equals(Errand.RUSH))) || !Errands.free(player)) return null;
        for (Fortune f : close) {
            State state = accords.state(realm, f.realm);
            if (secret ? state == State.WAR || state == State.RIVAL : state != State.WAR && state != State.RIVAL) if (Fortunes.far(new Fortune(realm), f) < 1500) return f;
        }
        return null;
    }

    private static Answer caravan(ServerPlayer player, Citizen who, Fortune mine, Fortune to) {
        // the number says who it is: a merchant
        long number = player.getRandom().nextInt(1_000_000) * 1000L + 2 + 4L * player.getRandom().nextInt(240);
        Errand e = new Errand(number, Errand.ESCORT, to.realm.name(), 1, 0, 2, mine.realm.centre(), mine.realm.name(), to.realm.centre(), 0, "accord:caravan:" + to.realm.centre().asLong());
        if (!Errands.accept(player, mine.realm, e)) return Answer.say(text("full"));
        return Answer.bye(any(who, "caravan.said", to.realm.name()));
    }

    private static Answer smuggle(ServerPlayer player, Citizen who, Fortune mine, Fortune to) {
        long ticks = (long) (3600 + Fortunes.far(mine, to) * 9);
        Errand e = new Errand(player.getRandom().nextLong(), Errand.RUSH, to.realm.name(), 1, 0, 2, mine.realm.centre(), mine.realm.name(), to.realm.centre(), ticks, "accord:smuggle:" + to.realm.centre().asLong());
        if (!Errands.accept(player, mine.realm, e)) return Answer.say(text("full"));
        return Answer.bye(any(who, "smuggle.said", to.realm.name()));
    }

    /** What the board of a place asks for because of its neighbours. */
    public static List<Errand> errands(ServerPlayer player, Realm realm, long day) {
        ServerLevel level = player.level();
        if (!AccordConfig.LIVES.get() || level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return List.of();
        Fortunes fortunes = Fortunes.of(level);
        Fortune f = fortunes.meet(realm, true);
        if (f == null) return List.of();
        List<Errand> all = new ArrayList<>();
        RandomSource dice = RandomSource.create(realm.seed() * 43 + realm.centre().asLong() + day * 1543);
        dice.nextInt();
        Accords accords = Accords.of(level);
        List<Fortune> close = fortunes.close(f);
        for (Fortune other : close) if (accords.war(realm, other.realm) != null) {
            all.add(new Errand(dice.nextLong(), Errand.SLAY, "soldiers", 3, 0, 2, realm.centre(), realm.name(), BlockPos.ZERO, 0, "accord:war:" + other.realm.name().replace(':', ' ').replace('|', ' ')));
            break;
        }
        Livelihood want = f.want();
        if (f.stock(want) < 30) {
            ItemStack thing = thing(want, realm, (int) day);
            all.add(new Errand(dice.nextLong(), Errand.BRING, BuiltInRegistries.ITEM.getKey(thing.getItem()).toString(), thing.getCount(), 0, 1, realm.centre(), realm.name(), BlockPos.ZERO, 0, "accord:aid:" + want.ordinal()));
        }
        return all;
    }

    /** Something of all this has been done, wherever that was. */
    public static void done(ServerPlayer player, Errand e) {
        String[] part = e.part("accord");
        if (part == null || part.length < 3) return;
        ServerLevel level = player.level();
        Fortunes fortunes = Fortunes.of(level);
        Fortune from = fortunes.at(e.place()), to = switch (part[1]) {
            case "caravan", "smuggle" -> fortunes.at(BlockPos.of(Long.parseLong(part[2])));
            default -> null;
        };
        if (from == null || to == null) return;
        dragonheroes.tale.Tales.did(player, "accord", 1);
        String who = player.getGameProfile().name();
        int day = Heralds.day(level);
        if (part[1].equals("caravan")) {
            to.add(from.makes, 32);
            from.add(to.makes, 18);
            to.richer(3);
            from.richer(4);
            Courts.happened(level, fortunes, from, to, Reason.TRADE, who, day);
            Accords.of(level).change(from.realm, to.realm, 5);
            Law.regard(player, to.realm, 6, 100);
        } else {
            // the watch looks into the bag of who comes from the other side
            float found = Math.clamp(0.34F - dragonheroes.Stat.DEXTERITY.worth(dragonheroes.Hero.of(player)) * 0.006F, 0.06F, 0.34F);
            if (level.getRandom().nextFloat() < found) {
                Law.regard(player, to.realm, -8, 100);
                player.sendSystemMessage(text("smuggle.found", to.realm.name()).withColor(0xF08A70));
                Chimes.tell(player, Chimes.TRUST_DOWN);
                Errands.drop(player, e);
                return;
            }
            to.add(from.makes, 24);
            Accords.of(level).happen(from.realm, to.realm, Reason.SMUGGLED, "", day);
            player.sendSystemMessage(text("smuggle.done", from.realm.name()).withColor(0xA8E8A0));
        }
        fortunes.setDirty();
    }

    /** It has been paid at the board. */
    public static void paid(ServerPlayer player, Realm realm, Errand e) {
        String[] part = e.part("accord");
        if (part == null || part.length < 3 || !part[1].equals("aid")) return;
        dragonheroes.tale.Tales.did(player, "accord", 1);
        Courts.aid(player, realm, Livelihood.values()[Math.floorMod(Integer.parseInt(part[2]), Livelihood.values().length)], SHARE);
    }

    // ---- those who are here for a visit

    @Nullable
    private static Answer visits(ServerPlayer player, Citizen who) {
        Realm from = Arrivals.from(who);
        if (who.role().equals("soldier") && who.isCaptive()) return Answer.ask(any(who, "soldier.hello"), spare(player, who));
        if (from == null) return null;
        return switch (who.role()) {
            case "trader" -> Answer.say(any(who, "trader.hello", Heralds.name(from), Livelihood.of(from).title()));
            case "envoy" -> Answer.say(any(who, "envoy.hello", Heralds.name(from)));
            case "refugee" -> Answer.say(any(who, "refugee.hello", Heralds.name(from)));
            default -> null;
        };
    }

    private static List<Choice> guests(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        Realm from = Arrivals.from(who);
        // in a war some merchants think of others
        if (from == null && who.town() != null && who.role().isEmpty() && (who.job() == Job.MERCHANT || who.job() == Job.BEGGAR) && regard(player, who.realm()) > -10) {
            Fortunes fortunes = Fortunes.of(level);
            Fortune mine = fortunes.at(who.realm().centre());
            Fortune to = mine == null ? null : errand(player, who.realm(), fortunes.close(mine), Accords.of(level), true);
            if (to != null && !tried(player, "smuggle")) all.add(new Choice(id("smuggle"), text("smuggle"), text("smuggle.hint"), true, () -> {
                tries(player, "smuggle");
                return smuggle(player, who, mine, to);
            }));
        }
        return all;
    }

    /** What one can ask those who come from somewhere else. */
    private static List<Choice> strangers(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        Realm from = Arrivals.from(who);
        if (from == null) return all;
        if (who.role().equals("envoy") || who.role().equals("trader") || who.role().equals("refugee")) all.add(new Choice(id("how"), text("how", Heralds.name(from)), null, true, () -> Answer.say(how(level, who, from))));
        if (who.role().equals("envoy") || who.role().equals("trader")) all.add(new Choice(id("greet"), text("greet", Heralds.name(from)), tried(player, "greet" + from.centre()) ? text("tomorrow") : null, !tried(player, "greet" + from.centre()), () -> {
            tries(player, "greet" + from.centre());
            Law.regard(player, from, 2, 30);
            return Answer.say(any(who, "greet.said", from.name()));
        }));
        return all;
    }

    /** Whoever has lost everything is glad of something to eat. */
    private static List<Choice> feeds(ServerPlayer player, Citizen who) {
        Realm from = who.role().equals("refugee") ? Arrivals.from(who) : null;
        if (from == null) return List.of();
        ItemStack hand = player.getMainHandItem();
        boolean food = hand.has(DataComponents.FOOD) && hand.getCount() >= 3, again = tried(player, "feed" + who.soul());
        return List.of(new Choice(id("feed"), food ? text("feed", 3, hand.getHoverName()) : text("feed.none"), again ? text("tomorrow") : food ? null : text("feed.hint"), food && !again, () -> {
            tries(player, "feed" + who.soul());
            if (!player.isCreative()) hand.shrink(3);
            Law.regard(player, from, 5, 80);
            if (Realms.of(player.level()).at(player.position()) instanceof Realm here) Law.regard(player, here, 2, 60);
            Minds.remember(player, who, Deed.FED);
            Chimes.tell(player, Chimes.TRUST_UP);
            Skill.teach(player, "help", 10);
            return Answer.say(any(who, "feed.thanks", from.name()));
        }).now(72));
    }

    /** What the player can do with one who has given up. */
    private static List<Choice> spare(ServerPlayer player, Citizen who) {
        Realm of = who.side();
        return List.of(new Choice(id("soldier/aid"), text("soldier.aid"), text("soldier.aid.hint", of == null ? "?" : of.name()), true, () -> {
            if (of != null) Law.regard(player, of, 6, 60);
            Minds.remember(player, who, Deed.SAVED);
            Skill.teach(player, "help", 10);
            Chimes.tell(player, Chimes.TRUST_UP);
            Fray.spared(player, who);
            return Answer.bye(any(who, "soldier.thanks"));
        }), new Choice(id("soldier/go"), text("soldier.go"), null, true, () -> {
            Fray.spared(player, who);
            return Answer.bye(any(who, "soldier.goes"));
        }));
    }

    /** How things are where they come from, in two sentences. */
    static Component how(ServerLevel level, Citizen who, Realm from) {
        Fortunes fortunes = Fortunes.of(level);
        Fortune f = fortunes.meet(from, false);
        if (f == null) return any(who, "how.2");
        MutableComponent line = Component.empty().append(any(who, "how." + f.step(), f.want().goods()));
        Accords accords = Accords.of(level);
        for (Fortune o : fortunes.close(f)) {
            State state = accords.state(from, o.realm);
            if (state == State.WAR || state == State.TRUCE || state == State.ALLY) return line.append(" ").append(any(who, "how." + state.name().toLowerCase(java.util.Locale.ROOT), Heralds.name(o.realm)));
        }
        return line;
    }
}
