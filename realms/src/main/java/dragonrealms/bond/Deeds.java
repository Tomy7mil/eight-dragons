package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Dealings;
import dragonrealms.build.Homes;
import dragonrealms.crime.Law;
import dragonrealms.people.Folks;
import dragonrealms.people.Wares;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Objects;
import java.util.UUID;

/** Buying houses: where one is trusted, with emeralds; and the new home is where the family lives from then on. */
public final class Deeds {
    /** how much a place has to think of somebody before it sells to them */
    private static final int TRUST = 20;

    private Deeds() {
    }

    /** Somebody has clicked on the sign of a house that is for sale, or on that of one that has been sold. */
    public static void offer(ServerPlayer player, Realm realm, int index) {
        ServerLevel level = player.level();
        UUID owner = Homes.owner(level, realm, index);
        if (owner != null) {
            Homes.Owned own = Homes.of(level, owner).stream().filter(o -> o.home().index() == index && o.realm().centre().equals(realm.centre())).findFirst().orElse(null);
            if (own == null) return;
            if (owner.equals(player.getUUID())) back(player, realm, own.home());
            else tell(player, Words.text("deed.owner", own.name()));
            return;
        }
        Homes.Home home = Homes.free(level, realm).stream().filter(h -> h.index() == index).findFirst().orElse(null);
        if (home == null) return;
        int regard = Realms.of(level).standing(realm, player).regard(), price = Dealings.price(player, home.price());
        if (regard < TRUST) {
            tell(player, Words.text("deed.trust", realm.name(), regard, TRUST));
            return;
        }
        Vows.ask(player, "deed", Words.text("deed.ask", Words.text("deed." + home.size()), realm.name(), home.beds().size(), price), (p, yes) -> {
            if (!yes || Homes.owner(p.level(), realm, index) != null) return;
            if (!Wares.pay(p, price)) {
                tell(p, Words.text("deed.poor", price));
                return;
            }
            if (!Homes.claim(p.level(), realm, p.getUUID(), index)) {
                Folks.give(p, new ItemStack(Items.EMERALD, price));
                return;
            }
            settle(p, home);
            Dealings.dealt(p, price);
            Law.regard(p, realm, 6, 100);
            BondNet.scene(p, "home", Words.text("scene.deed"), java.util.List.of(Words.text("scene.deed.0"), Words.text("scene.deed.1", realm.name()), Words.text("scene.deed.2")), -1);
        });
    }

    private static void settle(ServerPlayer player, Homes.Home home) {
        GlobalPos at = GlobalPos.of(player.level().dimension(), home.inside().immutable());
        Bonds bonds = Bonds.of(player);
        bonds.settle(player.getUUID(), at);
        Chimes.tell(player, Chimes.ROOM);
        dragonheroes.Chronicle.learn(player, "home");
        for (Soul soul : bonds.household(player.getUUID())) if (soul.body != null) soul.body.entity().discard();
    }

    /** The own house: to live in it, or to give it back for half of its price. */
    private static void back(ServerPlayer player, Realm realm, Homes.Home home) {
        GlobalPos now = Bonds.of(player).hearth(player.getUUID());
        BlockPos here = home.inside();
        if (now == null || !Objects.equals(now.dimension(), player.level().dimension()) || !home.has(now.pos()) && !now.pos().equals(here)) {
            settle(player, home);
            tell(player, Words.text("news.home"));
            return;
        }
        int half = home.price() / 2;
        Vows.ask(player, "deed", Words.text("deed.back", half), (p, yes) -> {
            if (!yes || !Homes.leave(p.level(), realm, p.getUUID(), home.index())) return;
            Bonds.of(p).settle(p.getUUID(), null);
            Folks.give(p, new ItemStack(Items.EMERALD, half));
            tell(p, Words.text("deed.gone"));
        });
    }

    private static void tell(ServerPlayer player, Component line) {
        player.sendSystemMessage(line.copy().withColor(0xE9D8B0));
    }
}
