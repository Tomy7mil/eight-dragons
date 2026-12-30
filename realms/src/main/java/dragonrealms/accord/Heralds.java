package dragonrealms.accord;

import dragonheroes.Chimes;
import dragonrealms.people.Minds;
import dragonrealms.people.Tidings;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** Who gets to know what happens between places: those who are there at once, the rest from mouth to mouth. */
final class Heralds {
    private Heralds() {
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("accord.dragon_realms." + key, with);
    }

    /** the name of a place, in the colour in which it stands out */
    static Component name(Realm realm) {
        return Component.literal(realm.name()).withColor(0xFFE0A0);
    }

    static boolean in(ServerPlayer player, Realm realm) {
        return Realms.of(player.level()).at(player.position()) instanceof Realm here && here.centre().equals(realm.centre());
    }

    /** To the players who are in one of these places now. */
    static void tell(ServerLevel level, Component line, int color, @Nullable SoundEvent sound, Realm... where) {
        for (ServerPlayer player : level.players()) for (Realm realm : where) if (in(player, realm)) {
            player.sendSystemMessage(Component.empty().append(line).withStyle(s -> s.withColor(color)));
            if (sound != null) Chimes.tell(player, sound);
            break;
        }
    }

    /** To those who are somewhere else and care for one of these places: what is told on the roads. */
    static void far(ServerLevel level, Component line, Realm... about) {
        for (ServerPlayer player : level.players()) {
            boolean cares = false, there = false;
            for (Realm realm : about) {
                there |= in(player, realm);
                cares |= Realms.of(level).standing(realm, player).regard() >= 25;
            }
            if (cares && !there) player.sendSystemMessage(text("far").append(" ").append(line).withColor(0xC8B890));
        }
    }

    /** Both places will talk about it for days, each of the other one. */
    static void news(ServerLevel level, Tidings.Sort sort, Realm a, Realm b, String who, java.util.@Nullable UUID player) {
        Tidings.tell(level, a, sort, 0, who, Component.literal(b.name()), player);
        Tidings.tell(level, b, sort, 0, who, Component.literal(a.name()), player);
    }

    static int day(ServerLevel level) {
        return Minds.day(level);
    }
}
