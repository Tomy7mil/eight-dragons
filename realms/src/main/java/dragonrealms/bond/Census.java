package dragonrealms.bond;

import dragonrealms.people.Minds;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** For the sheet of the hero: who there is, how they are and where. */
final class Census {
    private Census() {
    }

    /** @param soul whom the player sends for, or 0 to look only */
    static void answer(ServerPlayer player, long soul) {
        Bonds bonds = Bonds.of(player);
        Soul one = soul == 0 ? null : bonds.soul(soul);
        if (one != null && one.away()) Expeditions.recall(player, one.id);
        else if (one != null && Band.commands(player, one) && one.life == Soul.Life.BAND && one.hurt == 0 && one.down == 0) {
            Band.order(player, one, Soul.Order.FOLLOW, null);
            int slot = bonds.band(player.getUUID()).indexOf(one);
            if (one.body == null || one.body.entity().level() != player.level() || one.body.entity().distanceToSqr(player) > 144) Band.bring(player, one, Math.max(0, slot));
        }
        // somebody who lives in a home of their own comes along again, if there is room for one more
        if (one != null && one.life == Soul.Life.HOME && Band.commands(player, one) && one.grown() && one.hurt == 0) {
            if (!House.go(player, one)) player.sendOverlayMessage(Words.text("full").withColor(0xE8B898));
            else if (one.body == null || one.body.entity().level() != player.level() || one.body.entity().distanceToSqr(player) > 144) Band.bring(player, one, Math.max(0, bonds.band(player.getUUID()).indexOf(one)));
        }
        List<BondNet.Person> all = new ArrayList<>();
        UUID me = player.getUUID();
        for (Soul s : bonds.all(me)) all.add(of(player, bonds, s, 0));
        bonds.household(me).stream().sorted(Comparator.<Soul>comparingInt(s -> s.birth == null ? -1000000 : s.birth.day)).forEach(s -> all.add(of(player, bonds, s, 1)));
        List<BondNet.Person> friends = new ArrayList<>();
        bonds.ties(me).keySet().stream().map(bonds::soul).filter(s -> s != null && s.life == Soul.Life.SPOT && (Minds.own(player, s.id) >= Friendship.Level.KNOWN.from || bonds.tie(me, s.id).couple())).sorted(Comparator.comparingInt(s -> -Minds.own(player, s.id))).limit(60).forEach(s -> friends.add(of(player, bonds, s, 2)));
        all.addAll(friends);
        PacketDistributor.sendToPlayer(player, new BondNet.Everybody(all.size() > 96 ? all.subList(0, 96) : all, Leader.room(player)));
    }

    private static BondNet.Person of(ServerPlayer player, Bonds bonds, Soul s, int what) {
        Tie tie = bonds.tie(player.getUUID(), s.id);
        int like = Minds.own(player, s.id);
        boolean child = s.birth != null && !s.birth.grown();
        Component line = tie.couple() ? Courtship.state(tie) : child ? Words.text("age." + s.birth.age.id()) : s.birth != null ? Words.text("age.grown") : s.forced ? Words.text("page.forced") : s.wage > 0 ? Words.text("page.hired", s.wage) : Words.text("level." + Friendship.level(like).name().toLowerCase(java.util.Locale.ROOT));
        LivingEntity body = s.body == null ? null : s.body.entity();
        boolean spoken = s.birth == null && !s.forced && (tie.couple() || tie.love > 0);
        return new BondNet.Person(s.id, body == null || body.level() != player.level() ? -1 : body.getId(), (child ? s.guise.aged(s.birth.age) : s.guise).pack(), s.name(), what, Math.clamp(Math.round(like / 20F), 0, 5), Component.empty().append(line).append(" · ").append(child ? s.guise.people() : s.guise.title()),
                where(player, s, body), s.hurt == 0 && s.down == 0 && (what == 0 || s.life == Soul.Life.HOME && !child && Band.commands(player, s)), spoken ? tie.couple() ? tie.love : Courtship.heart(player, s.id, tie) : -1, spoken ? dragonrealms.date.Story.next(player, s) : Component.empty(), spoken || s.birth == null && !s.forced ? dragonrealms.date.Story.idea(player, s) : Component.empty());
    }

    private static Component where(ServerPlayer player, Soul s, @Nullable LivingEntity body) {
        if (s.hurt > 0) return Words.text("state.7", (s.hurt - player.level().getGameTime()) / 1200, String.format(java.util.Locale.ROOT, "%02d", Math.max(0, (s.hurt - player.level().getGameTime()) / 20 % 60)));
        if (s.trip != null) {
            long left = Math.max(0, (s.trip.back() - Expeditions.now(player.level().getServer())) / 20);
            Harvest.Good good = Harvest.of(s.trip.what());
            return Expeditions.text("where", good == null ? "" : new net.minecraft.world.item.ItemStack(good.item()).getHoverName(), left / 60, String.format(java.util.Locale.ROOT, "%02d", left % 60));
        }
        if (s.life == Soul.Life.HOME && s.house == null) return Words.text("page.home");
        if (s.life == Soul.Life.HOME) return Component.empty().append(Words.text("page.house")).append(s.house.dimension().equals(player.level().dimension()) ? "  (" + Math.round(Math.sqrt(s.house.pos().distToCenterSqr(player.position()))) + " m)" : "");
        GlobalPos at = body != null ? Soul.here(body.level(), body.blockPosition()) : s.life == Soul.Life.SPOT && s.spot != null ? s.spot : s.at;
        String place = s.life == Soul.Life.SPOT && s.realm != null ? s.realm.name() + "  " : "";
        if (at == null) return Component.literal(place);
        if (!at.dimension().equals(player.level().dimension())) return Component.literal(place).append(Words.text("elsewhere"));
        double far = Math.sqrt(at.pos().distToCenterSqr(player.position()));
        return Component.literal(place + (far < 10 ? "" : at.pos().getX() + ", " + at.pos().getZ() + "  (" + Math.round(far) + " m)")).append(far < 10 ? Words.text("page.here") : Component.empty());
    }
}
