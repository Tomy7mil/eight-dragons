package dragonrealms.friends;

import dragonheroes.Chimes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Two who trade. Nothing leaves the bag of anybody while they talk about it: what is offered is only named, place by place, and looked at again in every tick. When both have agreed
 * to the very same table, everything changes hands in one single step, or, if there is no room for it somewhere, nothing does. So there is nothing that could get lost or be there
 * twice when somebody closes the window, dies, or is gone all of a sudden.
 */
public final class Barter {
    /** how much each can offer; ticks before one can agree to something new */
    static final int PLACES = 12, RESTS = 20;
    private static final double FAR = 8;

    private static final class Side {
        final ServerPlayer player;
        /** by place in the bag: a copy of what is offered of it */
        final Map<Integer, ItemStack> offers = new TreeMap<>();
        boolean agrees;
        float health;

        Side(ServerPlayer player) {
            this.player = player;
            this.health = player.getHealth();
        }

        List<ItemStack> goods() {
            return List.copyOf(this.offers.values());
        }

        /** Whatever is not there any more is not offered either. @return whether something has changed */
        boolean look() {
            boolean changed = false;
            for (var e : List.copyOf(this.offers.entrySet())) {
                ItemStack now = this.player.getInventory().getItem(e.getKey()), was = e.getValue();
                if (now.getCount() >= was.getCount() && ItemStack.isSameItemSameComponents(now, was)) continue;
                changed = true;
                if (now.isEmpty() || !ItemStack.isSameItemSameComponents(now, was)) this.offers.remove(e.getKey());
                else this.offers.put(e.getKey(), was.copyWithCount(now.getCount()));
            }
            return changed;
        }

        /** The bag as it would be without what is offered. */
        List<ItemStack> without() {
            List<ItemStack> bag = Purse.copy(this.player);
            this.offers.forEach((slot, stack) -> bag.get(slot).shrink(stack.getCount()));
            return bag;
        }
    }

    private static final List<Barter> ALL = new ArrayList<>();
    private static int count;

    private final int id = ++count;
    private final Side one, two;
    private int edition = 1, rests;
    private Component note = Component.empty();

    private Barter(ServerPlayer one, ServerPlayer two) {
        this.one = new Side(one);
        this.two = new Side(two);
    }

    static void clear() {
        ALL.clear();
    }

    @Nullable
    private static Barter of(ServerPlayer player) {
        for (Barter b : ALL) if (b.one.player == player || b.two.player == player) return b;
        return null;
    }

    static boolean on(ServerPlayer player) {
        return of(player) != null;
    }

    static void begin(ServerPlayer one, ServerPlayer two) {
        if (on(one) || on(two) || one == two) return;
        for (ServerPlayer p : new ServerPlayer[]{one, two}) if (p.containerMenu != p.inventoryMenu) p.closeContainer();
        Barter b = new Barter(one, two);
        ALL.add(b);
        b.show();
    }

    private Side side(ServerPlayer player) {
        return this.one.player == player ? this.one : this.two;
    }

    private void show() {
        for (Side s : new Side[]{this.one, this.two}) {
            Side other = s == this.one ? this.two : this.one;
            FriendNet.send(s.player, new FriendNet.Table(this.id, other.player.getId(), this.edition, s.offers.entrySet().stream().map(e -> new FriendNet.Offered(e.getKey(), e.getValue().getCount())).toList(), other.goods(), s.agrees, other.agrees, this.rests, this.note));
        }
    }

    /** Something else lies on the table: nobody has agreed to that yet. */
    private void change() {
        this.edition++;
        this.rests = RESTS;
        this.one.agrees = this.two.agrees = false;
        this.show();
    }

    static void offer(ServerPlayer player, int id, int slot, int count) {
        Barter b = of(player);
        if (b == null || b.id != id || slot < 0 || slot >= Purse.PLACES) return;
        Side side = b.side(player);
        ItemStack there = player.getInventory().getItem(slot);
        int n = Math.clamp(count, 0, there.getCount());
        ItemStack was = side.offers.get(slot);
        if (n == 0 ? was == null : was == null && side.offers.size() >= PLACES) {
            b.show();
            return;
        }
        if (n == 0) side.offers.remove(slot);
        else side.offers.put(slot, there.copyWithCount(n));
        b.note = Component.empty();
        b.change();
    }

    static void agree(ServerPlayer player, int id, int edition) {
        Barter b = of(player);
        if (b == null || b.id != id) return;
        if (edition == FriendNet.LEAVE) {
            b.end(player, Asks.text("barter.left", player.getDisplayName()));
            return;
        }
        Side side = b.side(player);
        if (edition == FriendNet.WAIT) side.agrees = false;
        // only to what one has seen, and not in the same moment in which it was changed
        else if (edition == b.edition && b.rests <= 0 && !(b.one.offers.isEmpty() && b.two.offers.isEmpty())) side.agrees = true;
        if (b.one.agrees && b.two.agrees) b.swap();
        else b.show();
    }

    /** All at once or not at all. */
    private void swap() {
        if (this.one.look() | this.two.look()) {
            this.change();
            return;
        }
        List<ItemStack> first = this.one.goods(), second = this.two.goods();
        for (Side s : new Side[]{this.one, this.two}) if (!Purse.fits(s.without(), s == this.one ? second : first)) {
            this.note = Asks.text("barter.full", s.player.getDisplayName());
            this.one.agrees = this.two.agrees = false;
            this.show();
            return;
        }
        List<ItemStack> fromOne = take(this.one), fromTwo = take(this.two);
        fromTwo.forEach(stack -> Purse.put(this.one.player, stack));
        fromOne.forEach(stack -> Purse.put(this.two.player, stack));
        ALL.remove(this);
        for (Side s : new Side[]{this.one, this.two}) {
            s.player.inventoryMenu.broadcastChanges();
            FriendNet.send(s.player, new FriendNet.Cleared(this.id, true));
            Chimes.tell(s.player, Chimes.TRUST_UP, 0.6F, 1.1F);
        }
    }

    private static List<ItemStack> take(Side side) {
        List<ItemStack> all = new ArrayList<>();
        side.offers.forEach((slot, stack) -> all.add(side.player.getInventory().removeItem(slot, stack.getCount())));
        side.offers.clear();
        return all;
    }

    /** @param by who does not need to be told */
    private void end(@Nullable ServerPlayer by, Component why) {
        ALL.remove(this);
        for (Side s : new Side[]{this.one, this.two}) {
            FriendNet.send(s.player, new FriendNet.Cleared(this.id, false));
            if (s.player != by && !s.player.hasDisconnected()) s.player.sendOverlayMessage(why.copy().withColor(0xE9D8B0));
        }
    }

    static void gone(ServerPlayer player) {
        Barter b = of(player);
        if (b != null) b.end(player, Asks.text("barter.left", player.getDisplayName()));
    }

    static void tick(MinecraftServer server) {
        for (Barter b : List.copyOf(ALL)) {
            boolean over = false;
            for (Side s : new Side[]{b.one, b.two}) {
                ServerPlayer p = s.player;
                boolean hurt = p.getHealth() < s.health - 0.4F && p.hurtTime > 0;
                s.health = p.getHealth();
                if (p.hasDisconnected() || p.isRemoved() || !p.isAlive() || p.isSpectator()) {
                    b.end(p, Asks.text("barter.left", p.getDisplayName()));
                    over = true;
                } else if (hurt || p.containerMenu != p.inventoryMenu) {
                    b.end(null, Asks.text("barter.cut"));
                    over = true;
                }
                if (over) break;
            }
            if (over) continue;
            if (b.one.player.level() != b.two.player.level() || b.one.player.distanceToSqr(b.two.player) > FAR * FAR) {
                b.end(null, Asks.text("barter.far"));
                continue;
            }
            if (b.one.look() | b.two.look()) b.change();
            if (b.rests > 0 && --b.rests == 0) b.show();
        }
    }
}
