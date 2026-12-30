package dragonrealms.accord;

import dragonrealms.people.Citizen;
import dragonrealms.roam.Purpose;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Sagas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The few things that accords and people ask from levels, travellers and drawings of places, in one spot. */
public final class Links {
    /** Somebody of a place really leaves with a party. Set by who makes the parties; without them they are only away for some days. */
    public interface Leave {
        boolean go(ServerLevel level, dragonrealms.realm.Realm from, Purpose purpose, List<Long> souls);
    }

    public static Leave leave = (_, _, _, _) -> false;
    /** Whether somebody who does not fight by trade dares to stand up to this enemy; if so they do it. Set by who makes the fights. */
    public static java.util.function.BiPredicate<Citizen, LivingEntity> defend = (_, _) -> false;
    /** A place is doing well: it may finish what it was building. Set by who draws the places. */
    public static java.util.function.BiConsumer<ServerLevel, dragonrealms.realm.Realm> prosper = (_, _) -> {
    };

    private Links() {
    }

    public static void earn(Citizen who, Craft craft, float xp) {
        Sagas.earn(who, craft, xp);
    }

    public static void equip(Citizen who, ItemStack weapon) {
        if (weapon.isEmpty() || !(who.level() instanceof ServerLevel level)) return;
        // as in the gear of companions: the fourth place is the weapon
        Sagas.of(level.getServer()).equip(who.soul(), who.guise(), 4, weapon.copyWithCount(1));
    }

    public static boolean leaves(ServerLevel level, Citizen who, Purpose purpose) {
        return who.realm() != null && leave.go(level, who.realm(), purpose, List.of(who.soul()));
    }
}
