package dragonrealms.faith;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * What a player believes in and how much. It is kept on death and their own client knows it.
 * For a page about it: {@link #faith()}, {@link #rank()}, {@link #title()}, {@link #points()}, {@link #from()} and {@link #next()} for a bar, {@link #perk(Faith, int)}, {@link #task()}, {@link #pact()}.
 *
 * @param creed  id of the faith, or empty
 * @param task   something asked by a priest, or as a penance
 * @param hour   the last hour of prayer that was kept: three a day, counted from the first day
 * @param pact   whether it has been signed with blood
 * @param today  points got by killing this day, and which day it is
 * @param banned game time until which nobody takes them in
 * @param mercy  game time from which the last grace can happen again
 */
public record Devotion(String creed, int points, Task task, long hour, boolean pact, Today today, long banned, long mercy) {
    /** @param kind "slay", "bring" or "none"; @param what "unholy", "monsters", or the id of an item; @param absolves the place whose bounty it pays, for a penance */
    public record Task(String kind, String what, int need, int done, java.util.Optional<BlockPos> absolves) {
        public static final Task NONE = new Task("none", "", 0, 0, java.util.Optional.empty());
        static final Codec<Task> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("kind").forGetter(Task::kind), Codec.STRING.fieldOf("what").forGetter(Task::what), Codec.INT.fieldOf("need").forGetter(Task::need),
                Codec.INT.fieldOf("done").forGetter(Task::done), BlockPos.CODEC.optionalFieldOf("absolves").forGetter(Task::absolves)).apply(i, Task::new));
        static final StreamCodec<ByteBuf, Task> STREAM = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Task::kind, ByteBufCodecs.stringUtf8(128), Task::what, ByteBufCodecs.VAR_INT, Task::need, ByteBufCodecs.VAR_INT, Task::done,
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Task::absolves, Task::new);

        public boolean none() {
            return this.kind.equals("none");
        }

        public boolean over() {
            return !this.none() && this.done >= this.need;
        }

        /** "Mata a 12 no muertos o demonios (3)" */
        public MutableComponent text() {
            if (this.kind.equals("bring")) return Component.translatable("task." + DragonRealms.ID + ".bring", this.need, item().getDefaultInstance().getHoverName());
            return Component.translatable("task." + DragonRealms.ID + ".slay_" + this.what, this.need, Math.min(this.done, this.need));
        }

        public net.minecraft.world.item.Item item() {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(this.what));
        }
    }

    public record Today(long day, int got) {
        static final Codec<Today> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("day").forGetter(Today::day), Codec.INT.fieldOf("got").forGetter(Today::got)).apply(i, Today::new));
    }

    public static final int RANKS = 5;
    /** points that every rank asks for */
    private static final int[] NEEDS = {0, 60, 180, 400, 800};

    public static final Devotion NONE = new Devotion("", 0, Task.NONE, -1, false, new Today(-1, 0), 0, 0);
    public static final MapCodec<Devotion> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("creed").forGetter(Devotion::creed), Codec.INT.fieldOf("points").forGetter(Devotion::points),
            Task.CODEC.optionalFieldOf("task", Task.NONE).forGetter(Devotion::task), Codec.LONG.optionalFieldOf("hour", -1L).forGetter(Devotion::hour), Codec.BOOL.optionalFieldOf("pact", false).forGetter(Devotion::pact),
            Today.CODEC.optionalFieldOf("today", new Today(-1, 0)).forGetter(Devotion::today), Codec.LONG.optionalFieldOf("banned", 0L).forGetter(Devotion::banned), Codec.LONG.optionalFieldOf("mercy", 0L).forGetter(Devotion::mercy)).apply(i, Devotion::new));
    public static final StreamCodec<ByteBuf, Devotion> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Devotion::creed, ByteBufCodecs.VAR_INT, Devotion::points, Task.STREAM, Devotion::task, ByteBufCodecs.BOOL, Devotion::pact,
            ByteBufCodecs.VAR_LONG, Devotion::mercy, (creed, points, task, pact, mercy) -> new Devotion(creed, points, task, -1, pact, new Today(-1, 0), 0, mercy));

    public static Devotion of(Player player) {
        return player.getData(FaithContent.DEVOTION);
    }

    @Nullable
    public Faith faith() {
        return Arrays.stream(Faith.values()).filter(f -> f.id().equals(this.creed)).findFirst().orElse(null);
    }

    public boolean in(Faith faith) {
        return faith.id().equals(this.creed);
    }

    /** 1 to 5, or 0 for who believes in nothing. */
    public int rank() {
        if (this.creed.isEmpty()) return 0;
        int rank = 0;
        while (rank < RANKS && this.points >= NEEDS[rank]) rank++;
        return rank;
    }

    /** the points at which this rank began */
    public int from() {
        return this.rank() == 0 ? 0 : NEEDS[this.rank() - 1];
    }

    /** the points that the next one asks for, or -1 at the last */
    public int next() {
        return this.rank() == 0 || this.rank() == RANKS ? -1 : NEEDS[this.rank()];
    }

    /** the name of the rank, in the colour of the faith */
    public MutableComponent title() {
        Faith faith = this.faith();
        return faith == null ? Component.translatable("rank." + DragonRealms.ID + ".none") : title(faith, this.rank());
    }

    public static MutableComponent title(Faith faith, int rank) {
        return Component.translatable("rank." + DragonRealms.ID + "." + faith.id() + "." + rank).withColor(faith.color);
    }

    /** what that rank gives */
    public static MutableComponent perk(Faith faith, int rank) {
        return Component.translatable("perk." + DragonRealms.ID + "." + faith.id() + "." + rank);
    }

    Devotion withPoints(int points) {
        return new Devotion(this.creed, Math.max(0, points), this.task, this.hour, this.pact, this.today, this.banned, this.mercy);
    }

    Devotion withTask(Task task) {
        return new Devotion(this.creed, this.points, task, this.hour, this.pact, this.today, this.banned, this.mercy);
    }

    Devotion withHour(long hour) {
        return new Devotion(this.creed, this.points, this.task, hour, this.pact, this.today, this.banned, this.mercy);
    }

    Devotion withPact(boolean pact) {
        return new Devotion(this.creed, this.points, this.task, this.hour, pact, this.today, this.banned, this.mercy);
    }

    Devotion withToday(Today today) {
        return new Devotion(this.creed, this.points, this.task, this.hour, this.pact, today, this.banned, this.mercy);
    }

    Devotion withMercy(long mercy) {
        return new Devotion(this.creed, this.points, this.task, this.hour, this.pact, this.today, this.banned, mercy);
    }
}
