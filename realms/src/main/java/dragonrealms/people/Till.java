package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Dealings;
import dragonrealms.bond.Friendship;
import dragonrealms.compat.PacksLink;
import dragonrealms.friends.Purse;
import dragonrealms.realm.Job;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What people buy from a player: whatever belongs to their trade, see {@link Goods}, at a price that follows from what it is worth, see {@link Prices}. They have so much money for a day and no more,
 * and of what they have just bought much of they do not want as much. All sums are thousandths of an emerald: what is less than one is kept for the player until it is one.
 */
final class Till {
    static final int ONE = 1000;
    /** Of what they have bought: the price goes down to this part, the first emeralds of it hardly count, and most of it is forgotten by the next day. */
    private static final float FULL = 0.35F, SLOW = 10, FORGET = 0.35F;
    /** what can be bought back: so many things, until the next day is over */
    private static final int KEPT = 10;
    /** more kinds of things than these are not shown at once */
    private static final int MOST = 90;

    private Till() {
    }

    /** What somebody remembers of what they have bought. */
    static final class Book {
        static final Codec<Book> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("day", -1L).forGetter(b -> b.day), Codec.LONG.optionalFieldOf("spent", 0L).forGetter(b -> b.spent),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("had", Map.of()).forGetter(b -> b.had)).apply(i, Book::new));
        private long day, spent;
        /** of each thing, how much it was worth in all */
        private final Map<String, Float> had;

        private Book(long day, long spent, Map<String, Float> had) {
            this.day = day;
            this.spent = spent;
            this.had = new HashMap<>(had);
        }

        Book() {
            this(-1, 0, Map.of());
        }

        boolean empty() {
            return this.spent == 0 && this.had.isEmpty();
        }

        private void turn(long day) {
            if (day == this.day) return;
            float left = this.day < 0 || day < this.day ? 0 : (float) Math.pow(FORGET, Math.min(20, day - this.day));
            this.had.replaceAll((_, v) -> v * left);
            this.had.values().removeIf(v -> v < 0.05F);
            this.day = day;
            this.spent = 0;
        }
    }

    private static Book book(Citizen who) {
        Book book = who.town() == null || who.spot == null ? who.till : Lives.of((ServerLevel) who.level()).at(who.spot).till;
        book.turn(Wares.day(who));
        return book;
    }

    private static void changed(Citizen who) {
        if (who.spot != null) Lives.of((ServerLevel) who.level()).setDirty();
    }

    // ---- who buys what

    /** Whether they take anything now. Beggars only by night, when nobody asks where things come from. */
    static boolean buys(Citizen who) {
        if (all(who)) return who.job() != Job.BEGGAR || who.role().equals("fence") || Wares.night(who);
        return Goods.trades(who.job()) && (who.role().isEmpty() || who.role().equals("priest"));
    }

    /** Whether they take a bit of everything, for less. */
    private static boolean all(Citizen who) {
        return who.cargo != null || who.job() == Job.MERCHANT || who.job() == Job.BEGGAR || who.role().equals("peddler") || who.role().equals("fence") || who.role().equals("caravan");
    }

    /** What part of the price they pay, before anything else counts. */
    private static float part(ServerPlayer player, Citizen who) {
        return who.role().equals("fence") ? 0.62F + 0.05F * Guild.rank(player) : who.job() == Job.BEGGAR ? 0.55F : all(who) ? 0.78F : 1;
    }

    private static boolean takes(Citizen who, Set<Goods> kinds) {
        return all(who) || Goods.takes(who.job(), kinds);
    }

    // ---- what it brings

    /** For one of these, while they have not had any of it yet: more from those who think well of the player and from those who are short of what they deal with. In emeralds. */
    private static float rate(ServerPlayer player, Citizen who, ItemStack one) {
        ServerLevel level = player.level();
        int regard = Wares.regard(player, who), stock = Wares.stock(who);
        float more = regard <= -30 ? 0.7F : 1 + Math.clamp(regard, 0, 100) * 0.002F;
        more *= who.cargo != null ? 1 : stock < 20 ? 1.4F : stock < 35 ? 1.2F : 1;
        more *= 1 + (1 - Friendship.discount(player, who)) * 0.5F;
        if (Chat.haggled(player, who)) more *= 1.1F;
        more *= 1 + Dealings.percent(player, "good_seller");
        return Math.min(Prices.worth(level, one) * part(player, who) * more, Prices.most(level, one));
    }

    /** So many of them at once bring as much as one after the other. */
    private static long sum(float rate, float worth, float had, int many) {
        if (many <= 0 || rate <= 0) return 0;
        // the first of something precious is still paid in full
        double slow = Math.max(SLOW, 5 * worth);
        return (long) (ONE * rate * (FULL * many + (1 - FULL) * slow / worth * (Math.exp(-had / slow) - Math.exp(-(had + many * worth) / slow))));
    }

    /** What they have to spend on a day, in emeralds: some more than others, and all of them more in a place that is well off or on the day of the market. */
    private static int budget(Citizen who) {
        int base = switch (who.role()) {
            case "peddler" -> 50;
            case "fence" -> 60;
            default -> who.cargo != null ? 70 : switch (who.job()) {
                case LORD -> 90;
                case MERCHANT -> 64;
                case SMITH, MAGE -> 48;
                case COOK, MINER, TAMER -> 32;
                case HUNTER, PRIEST -> 26;
                case BEGGAR -> 16;
                default -> 20;
            };
        };
        float times = 0.85F + who.guise().dice(505) % 31 / 100F;
        if (who.town() != null) {
            times *= new float[]{0.5F, 0.75F, 1, 1.35F, 1.75F}[who.town().fortune().step()];
            if (who.town().market()) times *= 1.4F;
        }
        return Math.round(base * times);
    }

    /** What is left of it today. */
    static long left(Citizen who) {
        return buys(who) ? Math.max(0, (long) budget(who) * ONE - book(who).spent) : 0;
    }

    /** A player has paid them something: that is theirs to spend as well. */
    static void earns(Citizen who, int emeralds) {
        book(who).spent -= (long) emeralds * ONE;
        changed(who);
    }

    // ---- what a player carries

    /** The bag, the belt and what is in the pack on the back: never what is worn or held in the other hand. */
    private static List<Container> bags(ServerPlayer player) {
        List<Container> all = new ArrayList<>(List.of(player.getInventory()));
        Container pack = ModList.get().isLoaded("dragon_packs") ? PacksLink.worn(player) : null;
        if (pack != null) all.add(pack);
        return all;
    }

    private static int places(Container bag) {
        return bag instanceof net.minecraft.world.entity.player.Inventory ? Purse.PLACES : bag.getContainerSize();
    }

    static int count(ServerPlayer player, ItemStack one) {
        int have = 0;
        for (Container bag : bags(player)) for (int i = 0; i < places(bag); i++) if (ItemStack.isSameItemSameComponents(bag.getItem(i), one)) have += bag.getItem(i).getCount();
        return have;
    }

    /** Takes so many out of the bags. There have to be so many. */
    private static void take(ServerPlayer player, ItemStack one, int many) {
        for (Container bag : bags(player)) for (int i = 0; i < places(bag) && many > 0; i++) {
            ItemStack at = bag.getItem(i);
            if (ItemStack.isSameItemSameComponents(at, one)) many -= bag.removeItem(i, Math.min(many, at.getCount())).getCount();
        }
        player.inventoryMenu.broadcastChanges();
    }

    /** Everything that the player carries, first what they take, with its price, and then what they do not, with who would. */
    static List<Window.Offer> offers(ServerPlayer player, Citizen who) {
        List<Window.Offer> all = new ArrayList<>();
        if (!buys(who)) return all;
        List<ItemStack> kinds = new ArrayList<>();
        List<int[]> counts = new ArrayList<>();
        for (Container bag : bags(player)) for (int i = 0; i < places(bag); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty() || stack.is(Items.EMERALD) || stack.is(Items.EMERALD_BLOCK)) continue;
            int at = 0;
            while (at < kinds.size() && !ItemStack.isSameItemSameComponents(kinds.get(at), stack)) at++;
            if (at == kinds.size()) {
                kinds.add(stack.copyWithCount(1));
                counts.add(new int[1]);
            }
            counts.get(at)[0] += stack.getCount();
        }
        for (int i = 0; i < kinds.size() && all.size() < MOST; i++) all.add(offer(player, who, kinds.get(i), counts.get(i)[0]));
        all.sort(Comparator.comparingInt((Window.Offer o) -> o.wanted() ? 0 : 1).thenComparingLong(o -> -o.all()));
        return all;
    }

    private static Window.Offer offer(ServerPlayer player, Citizen who, ItemStack one, int have) {
        Component why = why(who, one);
        if (why != null) return new Window.Offer(one, have, 0, 0, 0, 0, false, why);
        ServerLevel level = player.level();
        float rate = rate(player, who, one), worth = Prices.worth(level, one), had = book(who).had.getOrDefault(Prices.key(one), 0F);
        long left = left(who);
        int most = have;
        if (sum(rate, worth, had, have) > left) {
            // as many as there is still money for
            int low = 0;
            while (low < most) {
                int mid = (low + most + 1) / 2;
                if (sum(rate, worth, had, mid) <= left) low = mid;
                else most = mid - 1;
            }
        }
        long first = sum(rate, worth, had, 1);
        // something that is worth more than they have: they give all that is left, if it is not too little
        if (first > left && left >= 8 * ONE && left * 5 >= first) return new Window.Offer(one, have, 1, left, left, left, true, Component.translatable("shop.dragon_realms.why.rest"));
        int pile = Math.min(Math.min(have, one.getMaxStackSize()), most);
        boolean ask = Prices.special(one) || worth >= 8;
        Component poor = first > left ? Component.translatable("shop.dragon_realms.why.broke") : Component.empty();
        return new Window.Offer(one, have, most, first, sum(rate, worth, had, pile), sum(rate, worth, had, most), ask, poor);
    }

    /** Why they do not take it, or null. */
    @Nullable
    private static Component why(Citizen who, ItemStack one) {
        String no = Goods.unwanted(one);
        if (no != null) return Component.translatable("shop.dragon_realms.why." + no);
        Set<Goods> kinds = Goods.of(one);
        return takes(who, kinds) ? null : Component.translatable("shop.dragon_realms.who." + Goods.best(kinds).id());
    }

    // ---- small change, and what can be had back

    private static CompoundTag kept(ServerPlayer player) {
        CompoundTag all = player.getPersistentData();
        // this part goes along when somebody dies
        CompoundTag tag = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, tag);
        return tag;
    }

    /** What people still owe a player for small things: less than an emerald. */
    static long change(ServerPlayer player) {
        return kept(player).getLongOr("dragon_realms.change", 0);
    }

    private static void change(ServerPlayer player, long now) {
        if (now == 0) kept(player).remove("dragon_realms.change");
        else kept(player).putLong("dragon_realms.change", now);
    }

    /** Things that somebody has just bought and would give back for what they paid. */
    private record Kept(long soul, long day, ItemStack one, int count, float worth, long paid) {
        private static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(Kept::soul), Codec.LONG.fieldOf("day").forGetter(Kept::day), ItemStack.CODEC.fieldOf("one").forGetter(Kept::one), Codec.INT.fieldOf("count").forGetter(Kept::count),
                Codec.FLOAT.fieldOf("worth").forGetter(Kept::worth), Codec.LONG.fieldOf("paid").forGetter(Kept::paid)).apply(i, Kept::new));
    }

    private static List<Kept> list(ServerPlayer player) {
        List<Kept> all = new ArrayList<>();
        var ops = RegistryOps.create(NbtOps.INSTANCE, player.registryAccess());
        for (Tag t : kept(player).getListOrEmpty("dragon_realms.sold")) Kept.CODEC.parse(ops, t).ifSuccess(all::add);
        return all;
    }

    private static void list(ServerPlayer player, List<Kept> all) {
        var ops = RegistryOps.create(NbtOps.INSTANCE, player.registryAccess());
        ListTag tags = new ListTag();
        for (Kept k : all) Kept.CODEC.encodeStart(ops, k).ifSuccess(tags::add);
        if (tags.isEmpty()) kept(player).remove("dragon_realms.sold");
        else kept(player).put("dragon_realms.sold", tags);
    }

    private static boolean here(Kept k, Citizen who) {
        return k.soul == who.soul() && Wares.day(who) - k.day <= 1 && Wares.day(who) >= k.day;
    }

    /** The last things that this one has bought from the player, the newest first. */
    static List<Window.Past> past(ServerPlayer player, Citizen who) {
        return list(player).stream().filter(k -> here(k, who)).map(k -> new Window.Past(k.one, k.count, k.paid)).toList().reversed();
    }

    // ---- the deals

    /** So many of these change hands, or as many as there are and as there is money for. */
    static void sell(ServerPlayer player, Citizen who, ItemStack one, int many) {
        one = one.copyWithCount(1);
        int have = buys(who) && !one.is(Items.EMERALD) ? count(player, one) : 0;
        Window.Offer offer = have <= 0 ? null : offer(player, who, one, have);
        int n = offer == null || !offer.wanted() ? 0 : Math.min(many, offer.most());
        if (n <= 0) {
            Wares.show(player, who);
            return;
        }
        Book book = book(who);
        String key = Prices.key(one);
        float worth = Prices.worth(player.level(), one), had = book.had.getOrDefault(key, 0F);
        long paid = Math.min(sum(rate(player, who, one), worth, had, n), left(who));
        take(player, one, n);
        book.spent += paid;
        book.had.put(key, had + n * worth);
        changed(who);
        List<Kept> all = list(player);
        // the same again the same day: one line for both
        Kept last = all.isEmpty() ? null : all.getLast();
        if (last != null && last.soul == who.soul() && last.day == Wares.day(who) && ItemStack.isSameItemSameComponents(last.one, one)) {
            all.removeLast();
            all.add(new Kept(last.soul, last.day, one, last.count + n, worth, last.paid + paid));
        } else all.add(new Kept(who.soul(), Wares.day(who), one, n, worth, paid));
        while (all.size() > KEPT) all.removeFirst();
        list(player, all);
        long sum = change(player) + paid;
        change(player, sum % ONE);
        if (sum >= ONE) Wares.give(player, new ItemStack(Items.EMERALD, (int) (sum / ONE)));
        Wares.done(player, who, (int) (paid / ONE));
        Wares.changed(who);
    }

    /** Has something back that was sold a moment ago, for what was paid for it. */
    static void back(ServerPlayer player, Citizen who, ItemStack one, int many) {
        List<Kept> all = list(player);
        Kept it = null;
        for (Kept k : all) if (here(k, who) && k.count == many && ItemStack.isSameItemSameComponents(k.one, one)) it = k;
        long change = change(player);
        int emeralds = it == null ? 0 : (int) Math.max(0, Math.ceilDiv(it.paid - change, (long) ONE));
        if (it == null || !fits(player, it, emeralds) || !Wares.pay(player, emeralds)) {
            Wares.show(player, who);
            return;
        }
        all.remove(it);
        list(player, all);
        change(player, change + (long) emeralds * ONE - it.paid);
        Book book = book(who);
        if (it.day == book.day) book.spent -= it.paid;
        float worth = it.worth * many;
        book.had.computeIfPresent(Prices.key(one), (_, v) -> v - worth <= 0.05F ? null : v - worth);
        changed(who);
        for (int left = many; left > 0; ) {
            int n = Math.min(left, one.getMaxStackSize());
            Wares.give(player, one.copyWithCount(n));
            left -= n;
        }
        Wares.done(player, who, 0);
        Wares.changed(who);
    }

    private static boolean fits(ServerPlayer player, Kept k, int emeralds) {
        List<ItemStack> bag = Purse.copy(player), more = new ArrayList<>();
        // the money leaves room
        for (ItemStack s : bag) if (s.is(Items.EMERALD) && emeralds > 0 && !player.isCreative()) {
            int n = Math.min(emeralds, s.getCount());
            s.shrink(n);
            emeralds -= n;
        }
        for (int left = k.count; left > 0; left -= k.one.getMaxStackSize()) more.add(k.one.copyWithCount(Math.min(left, k.one.getMaxStackSize())));
        return Purse.fits(bag, more);
    }
}
