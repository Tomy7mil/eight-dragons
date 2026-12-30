package dragonrealms.friends;

import dragonrealms.DragonRealms;
import dragonrealms.bond.Kinship;
import dragonrealms.date.Company;
import dragonrealms.date.Dates;
import dragonrealms.date.Pair;
import dragonrealms.map.Shown;
import dragonrealms.people.Act;
import dragonrealms.people.Parley;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Window;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Doing things with another player, as with everybody else: crouch and use the empty hand on them, and the same kind of window opens as with people. What only concerns oneself, such as
 * a wave, happens at once; whatever touches the other one is asked of them first, see {@link Asks}.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Friends {
    /** Whom somebody has the window open with, and where they are in it. */
    private record With(ServerPlayer player, ServerPlayer other, Parley parley) implements Parley.Host {
        @Override
        public List<Choice> page(String page) {
            return Friends.page(this.player, this.other, Topic.of(page));
        }

        @Override
        public Component none(Topic topic) {
            return Company.sits(this.player) ? text("none.sits") : text("none." + topic.id);
        }

        @Override
        public Window.Head head() {
            return new Window.Head(Kinship.under(this.player, this.other), List.of());
        }

        void show(@Nullable Component line) {
            this.parley.send(this.player, this.other.getId(), this, line);
        }
    }

    private static final Map<UUID, With> OPEN = new HashMap<>();
    /** ticks after a blow during which one has other things to do */
    private static final int FIGHT = 100;
    private static final double REACH = 7;

    private Friends() {
    }

    private static MutableComponent text(String key, Object... with) {
        return Asks.text(key, with);
    }

    // ---- opening

    /** Whether somebody has just struck or been struck. */
    public static boolean fights(Player player) {
        int now = player.tickCount;
        return player.getLastHurtByMob() != null && now - player.getLastHurtByMobTimestamp() < FIGHT || player.getLastHurtMob() != null && now - player.getLastHurtMobTimestamp() < FIGHT || player.hurtTime > 0;
    }

    /** Whether a click of that player on another one is for this and for nothing else. The same on both sides. */
    public static boolean means(Player player, Entity target, InteractionHand hand) {
        if (!(target instanceof Player other) || hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isSpectator() || other.isSpectator()) return false;
        return player.isCrouching() || player.isPassenger() && player.getVehicle() instanceof net.minecraft.world.entity.Display;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onUse(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (!means(player, event.getTarget(), event.getHand())) return;
        if (fights(player) || Duel.on(player)) {
            if (player instanceof ServerPlayer one) one.sendOverlayMessage(Component.translatable("talk.dragon_realms.busy.you").withColor(0xE9E0CE));
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player instanceof ServerPlayer one && event.getTarget() instanceof ServerPlayer two) open(one, two);
    }

    public static void open(ServerPlayer player, ServerPlayer other) {
        if (player == other || !player.isAlive() || !other.isAlive()) return;
        With with = new With(player, other, new Parley());
        OPEN.put(player.getUUID(), with);
        Object[] waits = Asks.waiting(player, other);
        with.show(waits != null ? (Component) waits[1] : text("hello." + Math.floorMod(player.tickCount, 3), other.getDisplayName()));
    }

    /** The window has been closed. */
    public static void leaves(ServerPlayer player) {
        OPEN.remove(player.getUUID());
    }

    public static void picks(ServerPlayer player, ServerPlayer other, Identifier id) {
        With with = OPEN.get(player.getUUID());
        if (with == null || with.other != other) return;
        if (!near(player, other)) {
            shut(player);
            return;
        }
        if (with.parley.moves(id)) {
            // nobody has said anything: only the question goes
            with.show(with.parley.dropped(player.getRandom()));
            return;
        }
        Choice choice = with.parley.find(with, id);
        Answer[] answer = {Answer.nothing()};
        if (choice != null) dragonrealms.Safely.run("Something among friends", () -> answer[0] = choice.action().get());
        with.parley.hears(answer[0], false);
        if (answer[0].stays()) with.show(answer[0].line());
        else {
            shut(player);
            if (answer[0].line() != null) player.sendOverlayMessage(answer[0].line().copy().withColor(0xE9D8B0));
        }
    }

    private static boolean near(ServerPlayer player, ServerPlayer other) {
        return other.isAlive() && !other.hasDisconnected() && !other.isRemoved() && player.isAlive() && other.level() == player.level() && other.distanceToSqr(player) < REACH * REACH;
    }

    private static void shut(ServerPlayer player) {
        With with = OPEN.remove(player.getUUID());
        if (with != null) FriendNet.send(player, new Window.Shut(with.other.getId()));
    }

    // ---- what there is to do

    /** One line of the window. @param action what it leads to: something to say, or null for nothing new. It closes if {@code stays} is not set */
    public static Choice choice(String id, Component label, @Nullable Component hint, boolean open, boolean stays, Supplier<@Nullable Component> action) {
        return new Choice(DragonRealms.id("friend/" + id), label, hint, open, () -> new Answer(action.get(), stays));
    }

    /** The same groups as with people. */
    private static List<Choice> page(ServerPlayer player, ServerPlayer other, Topic topic) {
        List<Choice> all = new ArrayList<>();
        // who sits at a table with somebody has the hands full
        if (Company.sits(player)) {
            if (topic != Topic.US) return all;
            all.add(choice("toast", text("toast"), null, true, false, () -> {
                Company.toast(player);
                return null;
            }).now(90));
            all.addAll(Kinship.options(player, other));
            return all;
        }
        switch (topic) {
            case TALK -> signs(all, player, other);
            case WORK -> all.add(ask(player, other, "barter", text("barter"), null, Barter::begin).now(70));
            case HELP -> {
                Object[] waits = Asks.waiting(player, other);
                if (waits != null) {
                    all.add(choice("yes", text("yes"), null, true, false, () -> {
                        Asks.answer(player, (int) waits[0], true);
                        return null;
                    }).now(98));
                    all.add(choice("no", text("no.button"), null, true, true, () -> {
                        Asks.answer(player, (int) waits[0], false);
                        return null;
                    }).now(97));
                }
                if (Aid.hurt(other)) all.add(Aid.choice(player, other).now(88));
                all.add(Leads.choice(player, other).now(30));
                boolean shown = Shown.to(player, other.getUUID());
                all.add(choice("marks", text(shown ? "marks.off" : "marks"), shown ? text("marks.on") : Shown.count(player) == 0 ? text("marks.zero") : text("marks.hint", Shown.count(player)), true, true, () -> {
                    Shown.show(player, other.getUUID(), !shown);
                    if (!shown && !Asks.quiet(other)) other.sendOverlayMessage(text("marks.told", player.getDisplayName()).withColor(0xE9D8B0));
                    return text(shown ? "marks.hidden" : "marks.shown", other.getDisplayName());
                }));
            }
            case GIVE -> gifts(all, player, other);
            case US -> {
                both(all, player, other);
                all.addAll(Kinship.options(player, other));
            }
            case LEARN -> all.add(ask(player, other, "duel", text("duel"), Duel.bar(player, other), Duel::begin).now(40));
            case MORE -> all.addAll(Kinship.ends(player, other));
        }
        return all;
    }

    /** Something that needs the yes of the other one. */
    public static Choice ask(ServerPlayer player, ServerPlayer other, String kind, Component label, @Nullable Component bar, BiConsumer<ServerPlayer, ServerPlayer> yes, Object... more) {
        Component why = bar != null ? bar : Asks.bar(player, other, kind);
        return choice(kind, label, why, why == null, false, () -> Asks.ask(player, other, kind, false, yes, more));
    }

    /** Begins something that says itself why it cannot. */
    private static BiConsumer<ServerPlayer, ServerPlayer> tries(java.util.function.BiFunction<ServerPlayer, ServerPlayer, @Nullable Component> what) {
        return (one, two) -> {
            Component why = what.apply(one, two);
            if (why != null) for (ServerPlayer p : new ServerPlayer[]{one, two}) p.sendOverlayMessage(why.copy().withColor(0xE9D8B0));
        };
    }

    private static void signs(List<Choice> all, ServerPlayer player, ServerPlayer other) {
        Object[][] acts = {{"wave", Act.WAVE, 60}, {"bow", Act.BOW, 40}, {"clap", Act.CLAP, 70}, {"cheer", Act.CHEER, 60}, {"laugh", Act.LAUGH, 60}, {"point", Act.POINT, 60}, {"dance", Act.DANCE, 200}};
        for (Object[] a : acts) all.add(choice((String) a[0], text("sign." + a[0]), null, true, false, () -> {
            // one looks at whom it is for
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, other.getEyePosition());
            Company.gesture(player, (Act) a[1], (int) a[2]);
            Gestures.began(player);
            return null;
        }).now(a[0].equals("wave") ? 20 : 0));
    }

    private static void both(List<Choice> all, ServerPlayer player, ServerPlayer other) {
        all.add(ask(player, other, "hug", text("hug"), null, tries((a, b) -> Pair.begin(a, b, Pair.Kind.HUG))).now(50));
        all.add(ask(player, other, "five", text("five"), null, tries((a, b) -> Pair.begin(a, b, Pair.Kind.FIVE))));
        if (Gestures.hand(player, other)) all.add(choice("hand", text("hand.off"), null, true, false, () -> {
            Gestures.let(player);
            return null;
        }));
        else all.add(ask(player, other, "hand", text("hand"), null, Gestures::take));
        all.add(ask(player, other, "sit", text("sit"), null, tries((a, b) -> Company.begin(a, b, Company.Kind.SIT, ItemStack.EMPTY))));
        all.add(ask(player, other, "dance", text("dance"), null, tries((a, b) -> Pair.begin(a, b, Pair.Kind.DANCE))));
        ItemStack food = food(player);
        all.add(ask(player, other, "meal", food.isEmpty() ? text("meal") : text("meal.with", food.getHoverName()), food.isEmpty() ? text("meal.need") : null, tries((a, b) -> {
            ItemStack now = food(a);
            if (now.isEmpty()) return text("meal.gone");
            ItemStack plate = now.copyWithCount(1);
            Component why = Company.begin(a, b, Company.Kind.MEAL, plate);
            if (why == null && !a.isCreative()) a.getInventory().clearOrCountMatchingItems(s -> ItemStack.isSameItemSameComponents(s, plate), false, 2, a.inventoryMenu.getCraftSlots());
            return why;
        }), food.isEmpty() ? Component.empty() : food.getHoverName()));
        all.add(ask(player, other, "outing", text("outing"), null, tries((a, b) -> Company.begin(a, b, Company.Kind.OUTING, ItemStack.EMPTY))));
    }

    /** Something of which there is enough for two: what feeds best, and nothing precious. */
    private static ItemStack food(ServerPlayer player) {
        ItemStack best = ItemStack.EMPTY;
        int most = 0;
        for (int i = 0; i < Purse.PLACES; i++) {
            ItemStack s = player.getInventory().getItem(i);
            var food = s.get(DataComponents.FOOD);
            if (food == null || food.nutrition() <= most || s.has(DataComponents.CUSTOM_NAME) || s.has(DataComponents.USE_REMAINDER) || s.getRarity() != net.minecraft.world.item.Rarity.COMMON || !player.isCreative() && player.getInventory().clearOrCountMatchingItems(o -> ItemStack.isSameItemSameComponents(o, s), true, 0, player.inventoryMenu.getCraftSlots()) < 2) continue;
            best = s;
            most = food.nutrition();
        }
        return best;
    }

    // ---- a present

    /** What one has at the belt. */
    private static void gifts(List<Choice> all, ServerPlayer player, ServerPlayer other) {
        boolean kin = Kinship.family(player, other);
        Component bar = kin ? null : Asks.bar(player, other, "give");
        for (int i = 0; i < 9; i++) {
            ItemStack gift = player.getInventory().getItem(i).copy();
            int slot = i;
            if (gift.isEmpty()) continue;
            all.add(choice("give" + i, Component.empty().append(gift.getCount() + " × ").append(gift.getHoverName()), bar, bar == null, kin, () -> {
                // family does not ask before giving something
                if (kin) return hand(player, other, slot, gift);
                return Asks.ask(player, other, "give", false, (a, b) -> a.sendOverlayMessage(hand(a, b, slot, gift).copy().withColor(0xE9D8B0)), gift.getCount(), gift.getHoverName());
            }).icon(gift));
        }
    }

    /** Only if it is still there and there is room for it: otherwise it stays where it is. */
    static Component hand(ServerPlayer from, ServerPlayer to, int slot, ItemStack gift) {
        ItemStack now = from.getInventory().getItem(slot);
        if (now.getCount() < gift.getCount() || !ItemStack.isSameItemSameComponents(now, gift)) return text("give.gone");
        if (!Purse.fits(Purse.copy(to), List.of(gift.copy()))) {
            to.sendOverlayMessage(text("give.full.you").withColor(0xE9D8B0));
            return text("give.full", to.getDisplayName());
        }
        ItemStack goes = from.getInventory().removeItem(slot, gift.getCount());
        from.inventoryMenu.broadcastChanges();
        Component what = Component.empty().append(goes.getCount() + " × ").append(goes.getHoverName());
        Purse.put(to, goes);
        to.inventoryMenu.broadcastChanges();
        to.sendOverlayMessage(text("give.got", from.getDisplayName(), what).withColor(0xE9D8B0));
        dragonheroes.Chimes.tell(to, dragonheroes.Chimes.TRUST_UP, 0.5F, 1.2F);
        return text("give.done", to.getDisplayName(), what);
    }

    // ---- the clock

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        dragonrealms.Safely.run("Questions between players", () -> Asks.tick(server));
        dragonrealms.Safely.run("Trades", () -> Barter.tick(server));
        dragonrealms.Safely.run("Duels", () -> Duel.tick(server));
        dragonrealms.Safely.run("Gestures of players", () -> Gestures.tick(server));
        dragonrealms.Safely.run("First aid", () -> Aid.tick(server));
        if (server.getTickCount() % 20 == 9) dragonrealms.Safely.run("Whom one goes to", () -> Leads.tick(server));
        if (!OPEN.isEmpty() && server.getTickCount() % 10 == 0) for (var e : List.copyOf(OPEN.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) OPEN.remove(e.getKey());
            else if (!near(p, e.getValue().other)) shut(p);
        }
    }

    /** Before anything of theirs is written down. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        OPEN.remove(player.getUUID());
        Barter.gone(player);
        Duel.gone(player);
        Asks.gone(player);
        Gestures.gone(player);
        Aid.gone(player);
        Leads.gone(player);
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        OPEN.clear();
        Barter.clear();
        Duel.clear();
        Asks.clear();
        Gestures.clear();
        Aid.clear();
        Leads.clear();
    }

    static boolean busy(ServerPlayer player) {
        return Dates.in(player) != null || Duel.on(player) || Barter.on(player);
    }
}
