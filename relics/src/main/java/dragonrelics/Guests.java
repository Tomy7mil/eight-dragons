package dragonrelics;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/**
 * Those who wear relics as players do and are none: the people who go with them. Whoever knows them says here whom they fight and with whom they stand, so that nothing that a relic does
 * ever falls on the wrong one. What they wear is in the slots of Curios as well.
 */
public final class Guests {
    /** @param foe whom they may hurt; friend: whom they help */
    public record Guest(Class<? extends LivingEntity> type, BiPredicate<LivingEntity, LivingEntity> foe, BiPredicate<LivingEntity, LivingEntity> friend) {
    }

    private static final List<Guest> ALL = new CopyOnWriteArrayList<>();

    private Guests() {
    }

    public static void welcome(Class<? extends LivingEntity> type, BiPredicate<LivingEntity, LivingEntity> foe, BiPredicate<LivingEntity, LivingEntity> friend) {
        ALL.add(new Guest(type, foe, friend));
    }

    @Nullable
    public static Guest of(@Nullable Entity who) {
        if (who == null || ALL.isEmpty()) return null;
        for (Guest guest : ALL) if (guest.type.isInstance(who)) return guest;
        return null;
    }

    /** Whether what this one wears counts: a player, or one of these, on the side of the server. */
    public static boolean wears(@Nullable Entity who) {
        return who instanceof ServerPlayer || of(who) != null && !who.level().isClientSide();
    }
}
