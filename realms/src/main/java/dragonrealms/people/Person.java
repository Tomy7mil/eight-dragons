package dragonrealms.people;

import dragonheroes.Race;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What the law (package crime) needs to know about somebody, and what it asks of them. The entity implements it. */
public interface Person {
    Job job();

    Race race();

    /** where they live, or null for somebody without a place */
    @Nullable
    Realm realm();

    /** neither asleep nor stunned */
    boolean awake();

    /** Looks more or less that way, close enough and with nothing between; who crouches must be closer, who cannot be seen is not seen, and the dark helps. */
    boolean sees(LivingEntity somebody);

    /** What they carry in their pockets, to be stolen; changes are kept. */
    List<ItemStack> pockets();

    /** Has seen a crime of this player: cries out and runs to the closest guard for that many ticks (guards go for the player at once). The law decides what comes next. */
    void alarm(ServerPlayer culprit, int ticks);

    /** The alarm is over, one way or the other. */
    void calm();

    /** Goes for that player until calmed (only those who fight; others hide). */
    void chase(ServerPlayer culprit);

    /** Something to say over the head for a moment: a key of the texts. */
    void say(String key);
}
