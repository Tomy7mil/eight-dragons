package dragonheroes.tale;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonheroes.Chronicle;
import dragonheroes.Content;
import dragonheroes.Dealings;
import dragonheroes.DragonHeroes;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Runes;
import dragonheroes.Stat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The story as it is lived: it sees by itself what has been done, in any order, pays for it, and says what comes next. Players who follow it together share it.
 * Other mods tell it what happens with {@link #did}.
 */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Tales {
    /** how close one has to be to share what is done if they do not go together, and how long somebody is new to a world */
    private static final int NEAR = 64, YOUNG = 20 * 60 * 10;
    /** set by the mod with the people */
    @Nullable
    public static Cast cast;

    /** @param by who did it, or empty */
    private record Done(Story.Mission mission, int runes, String by) {
    }

    /** What each has done and has not been told yet. */
    private static final Map<UUID, List<Done>> PENDING = new HashMap<>();
    /** those who have been seen here before they were born */
    private static final Set<UUID> UNBORN = new HashSet<>();

    private Tales() {
    }

    // ---- what happens

    /**
     * Something was done: the kinds are those of what teaches (see dragonskills.Lesson), and hands, throw, wheel, tidy, plan, chat, accord, pray and book.
     * It counts from the first day on, whatever is being asked for.
     */
    public static void did(ServerPlayer player, String kind, int count) {
        int space = kind.indexOf(' ');
        if (space > 0) kind = kind.substring(0, space);
        if (count <= 0 || !Story.KINDS.contains(kind) || player.isSpectator()) return;
        add(player, kind, count);
        if (!Story.OWN.contains(kind)) for (ServerPlayer mate : mates(player)) add(mate, kind, count);
    }

    private static void add(ServerPlayer player, String kind, int count) {
        Tale tale = Tale.of(player);
        int now = tale.count(kind), most = 0;
        for (Story.Mission m : Story.missions()) if (!tale.done().contains(m.id())) for (Story.Need n : m.needs()) if (n.kind().equals("did") && n.what().equals(kind)) most = Math.max(most, n.most());
        if (now < most) player.setData(Content.TALE, tale.count(kind, Math.min(most, now + count)));
    }

    /** A scene has been seen to its end. */
    public static void seen(ServerPlayer player, String scene) {
        player.setData(Content.TALE, Tale.of(player).count("scene." + scene, 1));
    }

    /** What was answered in a scene. @param act see story.py */
    public static void answer(ServerPlayer player, String act) {
        int colon = act.indexOf(':');
        if (colon < 0) return;
        String what = act.substring(0, colon), how = act.substring(colon + 1);
        if (what.equals("mercy")) player.setData(Content.TALE, Tale.of(player).count(what, Integer.parseInt(how)));
        else if (what.equals("egg")) {
            int day = 1 + (int) (player.level().getServer().overworld().getGameTime() / 24000);
            Tale tale = Tale.of(player);
            // another one if the first was lost, but not every day
            if (tale.count("egg") > 0 && day - tale.count("egg") < 5) return;
            player.setData(Content.TALE, tale.count("egg", day));
            hand(player, Growth.thing("iceandfire:" + how));
        }
    }

    /** Whether somebody who has lost what was given in a scene may have it again. */
    public static boolean again(ServerPlayer player, String scene) {
        Tale tale = Tale.of(player);
        return scene.equals("egg") && tale.done().contains("egg") && !tale.done().contains("hatch") && 1 + player.level().getServer().overworld().getGameTime() / 24000 - tale.count("egg") >= 5;
    }

    /** Those who share what this one does: all who go together, and whoever is close. */
    static List<ServerPlayer> mates(ServerPlayer player) {
        Tale tale = Tale.of(player);
        List<ServerPlayer> all = new ArrayList<>();
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) {
            if (other == player || other.isSpectator() || !Hero.of(other).born()) continue;
            Tale his = Tale.of(other);
            if (his.state() != Tale.ON) continue;
            if (tale.together() && his.together() || other.level() == player.level() && other.distanceToSqr(player) < NEAR * NEAR) all.add(other);
        }
        return all;
    }

    // ---- whether it is done

    /** How much there is of something, never more than is needed. */
    public static int have(Player player, Story.Need need) {
        Tale tale = Tale.of(player);
        int have = switch (need.kind()) {
            case "born" -> Hero.of(player).born() ? 1 : 0;
            case "level" -> Hero.of(player).born() ? Stat.level(Hero.of(player)) : 0;
            case "known" -> {
                List<String> known = Chronicle.of(player).known();
                yield java.util.Arrays.stream(need.what().split("\\|")).anyMatch(known::contains) ? 1 : 0;
            }
            case "many" -> (int) Chronicle.of(player).known().stream().filter(k -> k.startsWith(need.what())).count();
            case "did" -> tale.count(need.what());
            case "scene" -> tale.count("scene." + need.what());
            case "at" -> (int) tale.seen().stream().filter(s -> Finder.fits(need.what(), s)).count();
            case "used" -> (player.getData(Content.GIFT).ready() > 0 ? 1 : 0) + (player.getData(Content.CRAFT).ready() > 0 ? 1 : 0);
            default -> player instanceof ServerPlayer p && server(p, need) ? need.most() : 0;
        };
        return Math.min(have, need.most());
    }

    private static boolean server(ServerPlayer player, Story.Need need) {
        return switch (need.kind()) {
            case "done" -> {
                var advancement = player.level().getServer().getAdvancements().get(Identifier.parse(need.what()));
                yield advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
            }
            case "has" -> Chronicle.has(player, need.what());
            case "from" -> {
                String[] from = need.what().split("\\|");
                yield player.getInventory().hasAnyMatching(s -> {
                    if (s.isEmpty() || !s.isDamageableItem()) return false;
                    Identifier id = BuiltInRegistries.ITEM.getKey(s.getItem());
                    for (String f : from) if (f.indexOf(':') < 0 ? id.getNamespace().equals(f) : id.toString().startsWith(f)) return true;
                    return false;
                });
            }
            case "stat" -> {
                Identifier stat = BuiltInRegistries.CUSTOM_STAT.getValue(Identifier.withDefaultNamespace(need.what()));
                yield stat != null && player.getStats().getValue(Stats.CUSTOM.get(stat)) > 0;
            }
            case "skill" -> Dealings.learnt(player) > 0;
            case "dragon" -> !player.level().getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(24), d -> d.isAlive() && d.isTame() && d.isOwnedBy(player)).isEmpty();
            default -> false;
        };
    }

    private static boolean met(ServerPlayer player, Story.Mission mission) {
        for (Story.Need n : mission.needs()) if (have(player, n) < n.most()) return false;
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7 || !player.isAlive() || player.isSpectator() || Story.chapters().isEmpty()) return;
        Tale tale = Tale.of(player);
        if (tale.state() == Tale.NEW) {
            if (!Hero.of(player).born()) UNBORN.add(player.getUUID());
            else if (UNBORN.remove(player.getUUID()) || player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) < YOUNG) begin(player, true);
            else {
                player.setData(Content.TALE, tale.state(Tale.OFFERED));
                tell(player, List.of(new News.Bit(News.OFFER, "", "", 0)));
            }
            return;
        }
        if (tale.state() != Tale.ON) return;
        if (player.tickCount % 40 == 7) look(player);
        for (Story.Mission m : Story.missions()) if (!tale.done().contains(m.id()) && met(player, m)) finish(player, m, "", true);
        settle(player);
        Finder.tick(player);
    }

    /** Which of the places that are asked for this is. */
    private static void look(ServerPlayer player) {
        Tale tale = Tale.of(player);
        for (Story.Mission m : Story.missions()) if (!tale.done().contains(m.id())) for (Story.Need n : m.needs()) if (n.kind().equals("at")) {
            BlockPos at = player.blockPosition();
            for (var structure : player.level().structureManager().getAllStructuresAt(at).keySet()) {
                Identifier id = player.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure);
                if (id == null || tale.seen().contains(id.toString()) || !Finder.fits(n.what(), id.toString())) continue;
                var start = player.level().structureManager().getStructureAt(at, structure);
                if (start == null || start.getPieces().isEmpty()) continue;
                player.setData(Content.TALE, tale.been(id.toString()));
                for (ServerPlayer mate : mates(player)) mate.setData(Content.TALE, Tale.of(mate).been(id.toString()));
                return;
            }
        }
    }

    // ---- when it is done

    /** @param by who did it, if it was somebody else @param paid nothing is paid twice */
    static void finish(ServerPlayer player, Story.Mission mission, String by, boolean paid) {
        Tale tale = Tale.of(player);
        if (tale.done().contains(mission.id())) return;
        player.setData(Content.TALE, tale.finished(mission.id()));
        if (!mission.was().isEmpty() && Chronicle.of(player).known().contains(mission.was())) paid = false;
        if (paid) {
            Runes.prize(player, mission.runes());
            for (String thing : mission.rewards()) hand(player, thing(player, thing));
            Dealings.teach(player, "story", 20);
        }
        PENDING.computeIfAbsent(player.getUUID(), _ -> new ArrayList<>()).add(new Done(mission, paid ? mission.runes() : 0, by));
        if (!mission.own() && by.isEmpty()) for (ServerPlayer mate : mates(player)) finish(mate, mission, player.getGameProfile().name(), true);
    }

    private static ItemStack thing(ServerPlayer player, String thing) {
        return thing.equals("@scroll") ? Dealings.scroll(player) : Growth.thing(thing);
    }

    private static void hand(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    /** Tells what has been done since the last time, and what comes next. */
    static void settle(ServerPlayer player) {
        List<Done> done = PENDING.remove(player.getUUID());
        List<News.Bit> news = new ArrayList<>();
        if (done != null) {
            if (done.size() < 3) for (Done d : done) news.add(new News.Bit(News.DONE, d.mission.id(), d.by, d.runes));
            else news.add(new News.Bit(News.SUM, String.join(",", done.stream().map(d -> d.mission.id()).toList()), "", done.stream().mapToInt(Done::runes).sum()));
            for (Story.Chapter c : Story.chapters()) {
                Tale tale = Tale.of(player);
                if (tale.told().contains("end." + c.id()) || !c.main().stream().allMatch(m -> tale.done().contains(m.id()))) continue;
                player.setData(Content.TALE, tale.telling("end." + c.id()));
                for (String thing : c.rewards()) hand(player, thing(player, thing));
                news.add(new News.Bit(News.END, c.id(), "", 0));
            }
        }
        next(player, news);
        if (!news.isEmpty()) tell(player, news);
        if (Story.over(Tale.of(player)) && done != null) dragonheroes.Title.look(player, false);
    }

    /** What comes next, if it is not the same as before. */
    private static void next(ServerPlayer player, List<News.Bit> news) {
        Tale tale = Tale.of(player);
        Story.Mission now = Story.now(tale);
        String id = now == null ? "" : now.id();
        if (id.equals(tale.last())) return;
        tale = tale.last(id);
        if (now != null) {
            if (!tale.told().contains(now.chapter()) && !now.side()) {
                tale = tale.telling(now.chapter());
                news.add(new News.Bit(News.OPEN, now.chapter(), "", 0));
            }
            news.add(new News.Bit(News.FRESH, id, "", 0));
        }
        player.setData(Content.TALE, tale);
        Finder.renew(player);
    }

    private static void tell(ServerPlayer player, List<News.Bit> news) {
        PacketDistributor.sendToPlayer(player, new News(List.copyOf(news)));
    }

    // ---- beginning, resting and catching up

    /** @param fresh somebody who has just come into this world: there is nothing to recognise */
    static void begin(ServerPlayer player, boolean fresh) {
        Tale tale = Tale.of(player);
        if (tale.state() == Tale.ON || !Hero.of(player).born()) return;
        boolean first = tale.state() != Tale.RESTS;
        player.setData(Content.TALE, tale.state(Tale.ON).last(""));
        List<News.Bit> news = new ArrayList<>();
        if (first && !fresh) recognise(player, news);
        next(player, news);
        tell(player, news);
        ahead(player);
    }

    /** All that somebody had done before the story came: it counts, but is not paid. They begin where they are, and what they never did waits for later. */
    private static void recognise(ServerPlayer player, List<News.Bit> news) {
        Tale tale = Tale.of(player);
        List<String> known = Chronicle.of(player).known(), done = new ArrayList<>(tale.done()), aside = new ArrayList<>(), told = new ArrayList<>(tale.told());
        look(player);
        for (Story.Mission m : Story.missions()) if (!done.contains(m.id()) && (!m.was().isEmpty() && known.contains(m.was()) || met(player, m))) done.add(m.id());
        // the chapter in which they are: the last one of which they know half
        List<Story.Chapter> all = Story.chapters();
        int at = 0;
        for (int i = 1; i < all.size(); i++) {
            List<Story.Mission> main = all.get(i).main();
            long have = main.stream().filter(m -> done.contains(m.id())).count();
            if (have * 2 >= main.size()) at = have == main.size() ? i + 1 : i;
        }
        for (int i = 1; i < Math.min(at, all.size()); i++) {
            Story.Chapter c = all.get(i);
            told.add(c.id());
            if (c.main().stream().allMatch(m -> done.contains(m.id()))) told.add("end." + c.id());
            for (Story.Mission m : c.main()) if (!done.contains(m.id())) aside.add(m.id());
        }
        player.setData(Content.TALE, new Tale(Tale.ON, List.copyOf(done), List.copyOf(aside), List.copyOf(told), tale.counts(), "", tale.together(), "", Tale.of(player).seen()));
        int more = done.size() - 1;
        if (more > 0) news.add(new News.Bit(News.KNOWN, all.get(Math.min(at, all.size() - 1)).id(), "", more));
    }

    /** Whoever comes later is told that somebody is ahead. */
    private static void ahead(ServerPlayer player) {
        Tale tale = Tale.of(player);
        mates(player).stream().filter(p -> tale.together() && missing(tale, Tale.of(p)) >= 3).findFirst().ifPresent(p -> tell(player, List.of(new News.Bit(News.AHEAD, "", p.getGameProfile().name(), 0))));
    }

    private static int missing(Tale mine, Tale his) {
        return (int) his.done().stream().filter(d -> !mine.done().contains(d)).count();
    }

    /** What another one has told already counts for this player too, with half of its runes. */
    static void catchUp(ServerPlayer player, ServerPlayer other) {
        Tale tale = Tale.of(player), his = Tale.of(other);
        if (tale.state() != Tale.ON || his.state() != Tale.ON || !tale.together() || !his.together()) return;
        List<News.Bit> news = new ArrayList<>();
        List<String> got = new ArrayList<>();
        int runes = 0;
        for (Story.Mission m : Story.missions()) if (his.done().contains(m.id()) && !Tale.of(player).done().contains(m.id())) {
            player.setData(Content.TALE, Tale.of(player).finished(m.id()));
            got.add(m.id());
            runes += m.runes() / 2;
        }
        if (got.isEmpty()) return;
        for (String told : his.told()) player.setData(Content.TALE, Tale.of(player).telling(told));
        Runes.prize(player, runes);
        news.add(new News.Bit(News.SUM, String.join(",", got), other.getGameProfile().name(), runes));
        next(player, news);
        tell(player, news);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Tale.of(player).state() == Tale.ON) {
            ahead(player);
            Finder.renew(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
        UNBORN.remove(event.getEntity().getUUID());
        Finder.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        PENDING.clear();
        UNBORN.clear();
        Finder.clear();
    }

    // ---- what the player says to the book

    public static void act(ServerPlayer player, String what, String id) {
        Tale tale = Tale.of(player);
        Story.Mission m = Story.mission(id);
        boolean on = tale.state() == Tale.ON;
        switch (what) {
            case "book" -> did(player, "book", 1);
            case "start" -> begin(player, false);
            case "rest" -> {
                if (on) player.setData(Content.TALE, tale.state(Tale.RESTS));
                Finder.forget(player.getUUID());
            }
            case "later" -> {
                if (!on || m == null || m.side() || tale.done().contains(id)) return;
                List<String> aside = new ArrayList<>(tale.aside());
                if (!aside.remove(id)) aside.add(id);
                player.setData(Content.TALE, (tale.follow().equals(id) ? tale.follow("") : tale).aside(aside));
                settle(player);
            }
            case "follow" -> {
                if (!on || m != null && tale.done().contains(id)) return;
                player.setData(Content.TALE, tale.follow(m == null ? "" : id));
                settle(player);
            }
            case "together" -> player.setData(Content.TALE, tale.together(!tale.together()));
            case "lead" -> {
                if (on) Finder.lead(player);
            }
            case "other" -> {
                if (on) Finder.other(player);
            }
            case "catch" -> {
                try {
                    ServerPlayer other = player.level().getServer().getPlayerList().getPlayer(UUID.fromString(id));
                    if (other != null && other != player) catchUp(player, other);
                } catch (IllegalArgumentException _) {
                    // nobody
                }
                page(player, "");
            }
            case "page" -> page(player, id);
            default -> {
            }
        }
    }

    private static void page(ServerPlayer player, String id) {
        Story.Mission m = Story.mission(id);
        Tale tale = Tale.of(player);
        List<News.Mate> mates = new ArrayList<>();
        for (ServerPlayer p : player.level().getServer().getPlayerList().getPlayers()) {
            Tale his = Tale.of(p);
            if (p == player || his.state() != Tale.ON || !his.together() || !tale.together() || missing(tale, his) < 1) continue;
            Story.Mission now = Story.now(his);
            mates.add(new News.Mate(p.getUUID(), p.getGameProfile().name(), missing(tale, his), now == null ? "" : now.chapter()));
        }
        PacketDistributor.sendToPlayer(player, new News.Page(id, m == null || m.recipe().isEmpty() ? List.of() : recipe(player.level(), m.recipe()), mates));
    }

    /** What it takes to make something, as the recipes of this world say it: each thing once, with how many. The last one is what comes out. Empty if it cannot be made. */
    private static List<ItemStack> recipe(ServerLevel level, String item) {
        ItemStack wanted = Growth.thing(item);
        if (wanted.isEmpty()) return List.of();
        List<ItemStack> best = List.of();
        for (var holder : level.getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof CraftingRecipe recipe)) continue;
            var info = recipe.placementInfo();
            if (info.isImpossibleToPlace()) continue;
            ItemStack made = result(recipe, level);
            if (!made.is(wanted.getItem())) continue;
            List<ItemStack> all = new ArrayList<>();
            for (int slot : info.slotsToIngredientIndex()) {
                if (slot < 0) continue;
                Ingredient ingredient = info.ingredients().get(slot);
                var first = ingredient.items().findFirst();
                if (first.isEmpty()) continue;
                ItemStack same = all.stream().filter(s -> s.is(first.get())).findFirst().orElse(null);
                if (same == null) all.add(new ItemStack(first.get()));
                else same.grow(1);
            }
            // dyeing or mending one is not making it
            if (all.stream().anyMatch(s -> s.is(wanted.getItem()))) continue;
            if (all.isEmpty() || !best.isEmpty() && best.size() - 1 <= all.size()) continue;
            all.add(made);
            best = all;
        }
        return best;
    }

    private static ItemStack result(CraftingRecipe recipe, ServerLevel level) {
        var displays = recipe.display();
        return displays.isEmpty() ? ItemStack.EMPTY : displays.getFirst().result().resolveForFirstStack(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level));
    }

    // ---- blows that count

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player || !(event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy)) return;
        if (player.getMainHandItem().isEmpty() || Dealings.dual(player)) did(player, "hands", 1);
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getInflictedDamage() <= 0 || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        Entity by = event.getSource().getDirectEntity();
        if (by instanceof ThrownTrident || by != null && by != player && BuiltInRegistries.ENTITY_TYPE.getKey(by.getType()).getNamespace().equals("spartan_weaponry_unofficial") && Dealings.thrown(by)) did(player, "throw", 1);
        DragonElement mine = DragonElement.of(event.getSource());
        if (mine == null) return;
        DragonElement his = DragonElement.of(event.getEntity());
        if (his != null && mine.against(his) > 1) did(player, "wheel", 1);
    }
}
