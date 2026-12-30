package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What has happened in every place, and what players have done anywhere. People do not know it at once: whoever was there tells it to who they
 * speak with, and some days later it is old news for everybody.
 */
public final class Tidings extends SavedData {
    /** What it is about, and how it leaves who hears it. */
    public enum Sort {
        KILLED(-25), THEFT(-10), FEAT(12), SAVED(15), DRAGON(-15), FIRE(-12), RAID(-15), DEFENDED(18), ARREST(8), WORKS(6), WEDDING(15), TOURNEY(12),
        CARAVAN(6), STRAYED(-8), WAR(-25), TRUCE(20), ACCORD(10), QUARREL(-8), DREAM(14);

        final int mood;

        Sort(int mood) {
            this.mood = mood;
        }
    }

    /**
     * @param soul   of the one that it happened to, or 0
     * @param who    name of a player who did it, or nothing if nobody knows
     * @param what   the other part of the story: a name, a beast, a thing
     */
    public record News(int id, Sort sort, long soul, String who, Component what, long time, Optional<UUID> player) {
        static final Codec<News> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(News::id), Codec.STRING.xmap(s -> Sort.valueOf(s.toUpperCase(Locale.ROOT)), s -> s.name().toLowerCase(Locale.ROOT)).fieldOf("sort").forGetter(News::sort),
                Codec.LONG.optionalFieldOf("soul", 0L).forGetter(News::soul), Codec.STRING.optionalFieldOf("who", "").forGetter(News::who), ComponentSerialization.CODEC.fieldOf("what").forGetter(News::what), Codec.LONG.fieldOf("time").forGetter(News::time),
                UUIDUtil.CODEC.optionalFieldOf("player").forGetter(News::player)).apply(i, News::new));

        /** How they tell it. */
        public Component line(RandomSource dice) {
            String key = "news." + DragonRealms.ID + "." + this.sort.name().toLowerCase(Locale.ROOT) + (this.who.isEmpty() ? ".unknown" : "");
            int n = Said.count(key);
            return Component.translatable(n == 0 ? key : key + "." + dice.nextInt(n), this.who, this.what);
        }
    }

    private record Page(BlockPos place, List<News> news) {
        static final Codec<Page> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("place").forGetter(Page::place), News.CODEC.listOf().fieldOf("news").forGetter(Page::news)).apply(i, Page::new));
    }

    private static final Codec<Tidings> CODEC = Page.CODEC.listOf().xmap(Tidings::new, t -> t.all.entrySet().stream().map(e -> new Page(e.getKey(), List.copyOf(e.getValue()))).toList());
    private static final SavedDataType<Tidings> TYPE = new SavedDataType<>(DragonRealms.id("tidings"), Tidings::new, CODEC, null);
    /** what is told of players everywhere */
    private static final BlockPos ANYWHERE = new BlockPos(0, -9999, 0);
    private static final int MOST = 12, OLD = 7 * 24000, TRAVELS = 14000;

    private final Map<BlockPos, List<News>> all = new HashMap<>();
    private int last;

    private Tidings() {
    }

    private Tidings(List<Page> pages) {
        for (Page page : pages) {
            this.all.put(page.place, new ArrayList<>(page.news));
            for (News n : page.news) this.last = Math.max(this.last, n.id);
        }
    }

    static Tidings of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** @param realm where it has happened, or null for what is told everywhere */
    public static News tell(ServerLevel level, @Nullable Realm realm, Sort sort, long soul, String who, Component what, @Nullable UUID player) {
        Tidings tidings = of(level);
        News news = new News(++tidings.last, sort, soul, who, what, level.getGameTime(), Optional.ofNullable(player));
        List<News> page = tidings.all.computeIfAbsent(realm == null ? ANYWHERE : realm.centre(), _ -> new ArrayList<>());
        page.addFirst(news);
        while (page.size() > MOST) page.removeLast();
        tidings.setDirty();
        return news;
    }

    /** What there is to know in a place, the last first; what has happened elsewhere takes some time to arrive. */
    List<News> here(ServerLevel level, Realm realm) {
        long now = level.getGameTime();
        List<News> found = new ArrayList<>();
        for (News n : this.all.getOrDefault(realm.centre(), List.of())) if (now - n.time < OLD) found.add(n);
        for (News n : this.all.getOrDefault(ANYWHERE, List.of())) if (now - n.time < OLD && now - n.time > TRAVELS) found.add(n);
        found.sort(java.util.Comparator.comparingLong(n -> -n.time));
        return found;
    }

    /** The greatest thing that a player has done lately, or null. */
    @Nullable
    News feat(ServerLevel level, UUID player) {
        for (News n : this.all.getOrDefault(ANYWHERE, List.of())) if (n.player.filter(player::equals).isPresent() && level.getGameTime() - n.time < OLD) return n;
        return null;
    }
}
