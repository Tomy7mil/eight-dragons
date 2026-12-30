package dragonskills.effect;

import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Things about a player that last until the server stops: cooldowns, streaks and what they have been doing. Times are game times. */
@EventBusSubscriber(modid = dragonskills.DragonSkills.ID)
public final class Memory {
    private static final Map<UUID, Memory> ALL = new HashMap<>();

    /** warrior */
    int fury;
    long furyUntil, lastStandAt = Long.MIN_VALUE / 2;
    /** archer */
    int shots;
    /** rogue */
    boolean hidden;
    /** jumps in the air since the ground */
    int jumped;
    int still;
    long hideAt;
    /** last hit given or taken; how long the shield makes the next one stronger, and until when a good company was counted */
    long foughtAt, shieldUntil, countedAt = Long.MIN_VALUE / 2;
    int allies, pets;
    /** little things that teach little: told once they are worth telling */
    private final Map<String, Float> saved = new HashMap<>();

    private record Labour(long since, float gained) {
    }

    private final Map<String, Labour> labours = new HashMap<>();

    // ---- for the skills of the ways: until when something lasts, when it may happen again, how often it has happened

    private final Map<Skill, Long> until = new HashMap<>(), again = new HashMap<>();
    final Map<Skill, Integer> counts = new HashMap<>();
    /** the last blow taken, spell cast, blow given and shot; when a creature was hit last, and which one */
    long hurtAt = Long.MIN_VALUE / 2, castAt = Long.MIN_VALUE / 2, struckAt = Long.MIN_VALUE / 2, shotAt = Long.MIN_VALUE / 2, preyAt = Long.MIN_VALUE / 2, freeAt = -1, tableAt = -1;
    @org.jspecify.annotations.Nullable
    UUID prey;
    /** blows in a row, spells in a row, shots in a row that found somebody; foes around, looked at once a second; ticks without a step; jumps off a wall */
    int combo, chain, found, foes, idle, walls;
    /** blocks that this player has put down: they hide nothing */
    private final java.util.LinkedHashSet<Long> placed = new java.util.LinkedHashSet<>();

    boolean on(Skill skill, long now) {
        return this.until.getOrDefault(skill, Long.MIN_VALUE) > now;
    }

    void last(Skill skill, long until) {
        this.until.put(skill, until);
    }

    /** Whether it may happen now; then the wait begins. */
    boolean may(Skill skill, long now, int wait) {
        if (this.again.getOrDefault(skill, Long.MIN_VALUE) > now) return false;
        this.again.put(skill, now + wait);
        return true;
    }

    /** Counts up to a number and starts again. @return whether it got there */
    boolean every(Skill skill, int times) {
        int n = this.counts.merge(skill, 1, Integer::sum);
        if (n < times) return false;
        this.counts.put(skill, 0);
        return true;
    }

    void place(net.minecraft.core.BlockPos pos) {
        this.placed.add(pos.asLong());
        if (this.placed.size() > 600) this.placed.remove(this.placed.getFirst());
    }

    /** Asked when it is broken: from then on the place is like any other. */
    boolean placed(net.minecraft.core.BlockPos pos) {
        return this.placed.remove(pos.asLong());
    }

    public static Memory of(ServerPlayer player) {
        return ALL.computeIfAbsent(player.getUUID(), id -> new Memory());
    }

    /** @return what is left of some experience, once the player has had enough of that kind of work */
    public float tire(String kind, float amount, long now, float enough, float tired, int window) {
        Labour labour = this.labours.get(kind);
        if (labour == null || now - labour.since > window || now < labour.since) labour = new Labour(now, 0);
        float worth = labour.gained >= enough ? amount * tired : amount;
        this.labours.put(kind, new Labour(labour.since, labour.gained + worth));
        return worth;
    }

    /** For what happens all the time and is worth almost nothing each time. */
    void save(String kind, float amount, ServerPlayer player) {
        if (!player.isCreative() && !player.isSpectator()) this.saved.merge(kind, amount, Float::sum);
    }

    /** Once a second: what adds up to something is paid. */
    void pay(ServerPlayer player) {
        for (Map.Entry<String, Float> e : this.saved.entrySet()) if (e.getValue() >= 1) {
            Progress.gain(player, e.getKey(), e.getValue());
            e.setValue(0F);
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ALL.clear();
        TamerSkills.forget();
        ArcherSkills.forget();
        MageWay.forget();
    }
}
