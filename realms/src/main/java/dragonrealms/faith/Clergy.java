package dragonrealms.faith;

import dragonheroes.Hero;
import dragonrealms.DragonRealms;
import dragonrealms.faith.item.Arm;
import dragonrealms.faith.item.Garment;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What one can ask a priest for. The screen of talk shows {@link #options} and sends back the id of the one that was chosen, which goes to {@link #choose}:
 * both run on the server, and choose checks everything again.
 */
public final class Clergy {
    /** @param id what goes to {@link #choose}; @param label what the button says; @param hint what it costs or gives; @param open whether it can be done now */
    public record Option(String id, Component label, Component hint, boolean open) {
    }

    private static final int BLESSING = 3, GIFT = 5, CURSE = 10, UNBIND = 300;

    private Clergy() {
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("clergy." + DragonRealms.ID + "." + key, with);
    }

    private static int emeralds(Player player) {
        return player.isCreative() ? 9999 : player.getInventory().countItem(Items.EMERALD);
    }

    private static boolean pay(ServerPlayer player, int emeralds) {
        if (player.isCreative()) return true;
        if (emeralds(player) < emeralds) return false;
        player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), false, emeralds, player.inventoryMenu.getCraftSlots());
        return true;
    }

    private static int bounty(ServerPlayer player, @Nullable Realm realm) {
        return realm == null ? 0 : Realms.of(player.level()).standing(realm, player).bounty();
    }

    private static int inRunes(int bounty) {
        return bounty * 25;
    }

    /** What the clergy of that faith offers to that player there. */
    public static List<Option> options(ServerPlayer player, Faith faith, @Nullable Realm realm) {
        List<Option> out = new ArrayList<>();
        Devotion d = Devotion.of(player);
        boolean own = d.in(faith);
        int money = emeralds(player), bounty = bounty(player, realm);
        if (d.faith() == null) out.add(new Option("join", text("join." + faith.id()), Devotions.mayJoin(player) ? text("join.hint") : text("join.banned"), Devotions.mayJoin(player)));
        if (own) {
            Devotion.Task task = d.task();
            if (task.none()) out.add(new Option("task", text("task"), text("task.hint"), true));
            else if (task.absolves().isEmpty()) out.add(new Option("deliver", text("deliver"), task.text(), task.over() || task.kind().equals("bring") && player.getInventory().countItem(task.item()) >= task.need()));
        }
        boolean free = own && d.rank() >= 2;
        if (d.faith() == null || !faith.hates(d.faith())) out.add(new Option("bless", text("bless." + faith.id()), free ? text("free") : text("cost", BLESSING), free || money >= BLESSING));
        out.add(new Option("donate", text(faith == Faith.SATANIC ? "offer" : "donate"), text("cost", GIFT), money >= GIFT));
        if (faith == Faith.CATHOLIC) {
            if (bounty > 0) {
                int price = Math.max(1, (bounty + 1) / 2);
                out.add(new Option("confess_emeralds", text("confess.emeralds"), text("confess.cost", price, bounty), money >= price));
                out.add(new Option("confess_runes", text("confess.runes"), text("confess.cost_runes", inRunes(bounty), bounty), Hero.of(player).runes() >= inRunes(bounty)));
                out.add(new Option("confess_task", text("confess.task"), text("confess.task.hint"), d.task().absolves().isEmpty()));
            }
            if (d.pact()) out.add(new Option("unbind", text("unbind"), text("cost_runes", UNBIND), Hero.of(player).runes() >= UNBIND));
        }
        if (faith == Faith.SATANIC) {
            out.add(d.pact() ? new Option("unbind", text("unbind"), text("cost_runes", UNBIND), Hero.of(player).runes() >= UNBIND) : new Option("pact", text("pact"), text("pact.hint"), player.getMaxHealth() > 12));
            out.add(new Option("curse", text("curse"), text("cost", CURSE), money >= CURSE));
        }
        if (own && d.rank() >= 2) out.add(new Option("shop", text("shop"), text("shop.hint"), true));
        if (own) out.add(new Option("leave", text("leave"), text("leave.hint"), true));
        return out;
    }

    public static List<Option> options(ServerPlayer player, Person priest) {
        return priest.realm() == null ? List.of() : options(player, priest.realm().faith(), priest.realm());
    }

    /** @return what the priest answers, or null if it could not be done */
    @Nullable
    public static Component choose(ServerPlayer player, Person priest, String id) {
        return priest.realm() == null ? null : choose(player, priest.realm().faith(), priest.realm(), id, priest instanceof Entity e ? e : null);
    }

    @Nullable
    public static Component choose(ServerPlayer player, Faith faith, @Nullable Realm realm, String id, @Nullable Entity priest) {
        if (options(player, faith, realm).stream().noneMatch(o -> o.id.equals(id) && o.open)) return null;
        Devotion d = Devotion.of(player);
        Realms realms = Realms.of(player.level());
        switch (id) {
            case "join" -> Devotions.join(player, faith);
            case "leave" -> Devotions.leave(player);
            case "bless" -> {
                if (!(d.in(faith) && d.rank() >= 2) && !pay(player, BLESSING)) return null;
                Devotions.bless(player, faith, Devotions.BLESSING);
            }
            case "donate" -> {
                if (!pay(player, GIFT)) return null;
                if (realm != null) Devotions.regard(player, realm, 4);
                if (d.in(faith)) Devotions.add(player, 6);
                player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1);
            }
            case "task" -> {
                Devotion.Task task = task(player, faith);
                Devotions.set(player, d.withTask(task));
                return task.text();
            }
            case "deliver" -> {
                if (!Devotions.finish(player)) return null;
            }
            case "confess_emeralds", "confess_runes" -> {
                int bounty = bounty(player, realm);
                if (id.equals("confess_emeralds")) {
                    if (!pay(player, Math.max(1, (bounty + 1) / 2))) return null;
                } else player.setData(dragonheroes.Content.HERO, Hero.of(player).withRunes(Hero.of(player).runes() - inRunes(bounty)));
                Realms.Standing s = realms.standing(realm, player);
                realms.set(realm, player, s.withRegard(Math.max(s.regard(), -5)).withBounty(0));
                Devotions.tell(player, "absolved", realm.name());
                FaithContent.award(player, "absolved");
            }
            case "confess_task" -> {
                Devotion.Task task = new Devotion.Task("slay", "unholy", 10 + Math.min(20, bounty(player, realm) / 4), 0, Optional.of(realm.centre()));
                Devotions.set(player, d.withTask(task));
                return task.text();
            }
            case "pact" -> {
                Devotions.set(player, d.withPact(true));
                player.hurtServer(player.level(), Grace.source(Faith.SATANIC, player, null), 2);
                dragonrealms.faith.mob.Sign.put(player.level(), dragonrealms.faith.mob.Sign.Kind.PENTAGRAM, Faith.SATANIC, null, player.position(), 2.4, 0, 10, 80);
                player.level().playSound(null, player, SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.4F, 0.8F);
                if (d.in(Faith.SATANIC)) Devotions.add(player, 40);
                FaithContent.award(player, "pact");
            }
            case "unbind" -> {
                player.setData(dragonheroes.Content.HERO, Hero.of(player).withRunes(Hero.of(player).runes() - UNBIND));
                Devotions.set(player, Devotion.of(player).withPact(false));
                player.level().playSound(null, player, Noises.CHAIN_SNAP, SoundSource.PLAYERS, 1, 0.8F);
            }
            case "curse" -> {
                if (!pay(player, CURSE)) return null;
                give(player, new ItemStack(FaithContent.DOLL.get()));
            }
            case "shop" -> shop(player, faith, priest);
            default -> {
                return null;
            }
        }
        return text(id + ".said." + faith.id());
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) net.minecraft.world.level.block.Block.popResource(player.level(), player.blockPosition(), stack);
    }

    private static Devotion.Task slay(String what, int need) {
        return new Devotion.Task("slay", what, need, 0, Optional.empty());
    }

    private static Devotion.Task bring(Item what, int need) {
        return new Devotion.Task("bring", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(what).toString(), need, 0, Optional.empty());
    }

    private static Devotion.Task task(ServerPlayer player, Faith faith) {
        List<Devotion.Task> all = switch (faith) {
            case CATHOLIC -> List.of(slay("unholy", 12), bring(Items.BREAD, 16), bring(Items.CANDLE, 6), bring(Items.HONEY_BOTTLE, 3), slay("unholy", 20));
            case SATANIC -> List.of(slay("monsters", 15), bring(Items.BONE, 20), bring(Items.SPIDER_EYE, 8), bring(Items.GUNPOWDER, 10), slay("monsters", 24));
            case OLD -> List.of(slay("monsters", 12), bring(Items.WHEAT_SEEDS, 24), bring(Items.HONEYCOMB, 5), bring(Items.OAK_SAPLING, 8), slay("unholy", 12));
        };
        return all.get(player.getRandom().nextInt(all.size()));
    }

    /** The confessional without anybody inside: absolves for emeralds only, and tells who has nothing to say so. */
    public static void booth(ServerPlayer player, Faith faith) {
        Realm realm = Realms.of(player.level()).at(player.position());
        if (faith != Faith.CATHOLIC || realm == null || realm.faith() != faith) {
            Devotions.whisper(player, "booth." + faith.id());
            return;
        }
        int bounty = bounty(player, realm);
        if (bounty <= 0) Devotions.whisper(player, "booth.clean");
        else if (choose(player, faith, realm, "confess_emeralds", null) == null) Devotions.whisper(player, "booth.poor", (bounty + 1) / 2);
    }

    // ---- what is sold to those who have earned it

    private static void sell(MerchantOffers offers, ItemLike what, int count, int emeralds, int seals, Faith faith, int uses) {
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, Math.min(64, emeralds)), seals == 0 ? Optional.empty() : Optional.of(new ItemCost(FaithContent.seal(faith), seals)), new ItemStack(what, count), uses, 0, 0));
    }

    public static MerchantOffers offers(Faith faith, int rank) {
        MerchantOffers offers = new MerchantOffers();
        if (faith == Faith.CATHOLIC) sell(offers, FaithContent.HOLY_WATER.get(), 3, 4, 0, faith, 12);
        if (faith == Faith.SATANIC) sell(offers, FaithContent.DOLL.get(), 1, 8, 0, faith, 6);
        sell(offers, FaithContent.symbol(faith), 1, 12, 0, faith, 2);
        sell(offers, FaithContent.BOOKS.get(faith).get(), 1, 18, 0, faith, 2);
        if (faith == Faith.OLD) return offers;
        if (rank >= 3) {
            sell(offers, FaithContent.seal(faith), 1, 10, 0, faith, 8);
            for (Arm.Kind kind : Arm.Kind.values()) if (kind.faith == faith) sell(offers, FaithContent.ARMS.get(kind).get(), 1, 40, 4, faith, 1);
        }
        if (rank >= 4) for (ArmorType type : List.of(ArmorType.BOOTS, ArmorType.LEGGINGS, ArmorType.HELMET, ArmorType.CHESTPLATE))
            sell(offers, FaithContent.GARMENTS.get(faith == Faith.CATHOLIC ? Garment.Suit.TEMPLAR : Garment.Suit.INFERNAL).get(type).get(), 1, type == ArmorType.CHESTPLATE ? 48 : 36, type == ArmorType.CHESTPLATE ? 8 : 5, faith, 1);
        return offers;
    }

    public static void shop(ServerPlayer player, Faith faith, @Nullable Entity priest) {
        new Counter(player, offers(faith, Devotion.of(player).rank()), priest).openTradingScreen(player, text("shop.title." + faith.id()), 1);
    }

    private static final class Counter implements Merchant {
        @Nullable
        private Player player;
        private final MerchantOffers offers;
        @Nullable
        private final Entity priest;

        Counter(Player player, MerchantOffers offers, @Nullable Entity priest) {
            this.player = player;
            this.offers = offers;
            this.priest = priest;
        }

        @Override
        public void setTradingPlayer(@Nullable Player player) {
            this.player = player;
        }

        @Override
        @Nullable
        public Player getTradingPlayer() {
            return this.player;
        }

        @Override
        public MerchantOffers getOffers() {
            return this.offers;
        }

        @Override
        public void overrideOffers(MerchantOffers offers) {
        }

        @Override
        public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
        }

        @Override
        public void notifyTradeUpdated(ItemStack stack) {
        }

        @Override
        public int getVillagerXp() {
            return 0;
        }

        @Override
        public void overrideXp(int xp) {
        }

        @Override
        public boolean showProgressBar() {
            return false;
        }

        @Override
        public SoundEvent getNotifyTradeSound() {
            return SoundEvents.VILLAGER_YES;
        }

        @Override
        public boolean isClientSide() {
            return false;
        }

        @Override
        public boolean stillValid(Player player) {
            return player == this.player && (this.priest == null || this.priest.isAlive() && this.priest.distanceToSqr(player) < 64);
        }
    }
}
