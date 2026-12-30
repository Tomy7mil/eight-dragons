package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Job;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** What has changed in the lives of people: what they dream of and how far they have got, another trade, a wedding, an honour. Only those to whom something has happened take any room. */
public final class Fates extends SavedData {
    /** One life. */
    static final class Fate {
        private record Life(String job, String honour, long spouse, long away, String owes, List<String> past, int pack) {
            static final Codec<Life> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("job", "").forGetter(Life::job), Codec.STRING.optionalFieldOf("honour", "").forGetter(Life::honour), Codec.LONG.optionalFieldOf("spouse", 0L).forGetter(Life::spouse),
                    Codec.LONG.optionalFieldOf("away", 0L).forGetter(Life::away), Codec.STRING.optionalFieldOf("owes", "").forGetter(Life::owes), Codec.STRING.listOf().optionalFieldOf("past", List.of()).forGetter(Life::past), Codec.INT.optionalFieldOf("guise", 0).forGetter(Life::pack)).apply(i, Life::new));
        }

        static final Codec<Fate> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(f -> f.soul), Codec.STRING.optionalFieldOf("dream", "").forGetter(f -> f.dream == null ? "" : f.dream.id()), Codec.INT.optionalFieldOf("progress", 0).forGetter(f -> f.progress),
                Codec.INT.optionalFieldOf("day", -1).forGetter(f -> f.day), Codec.INT.optionalFieldOf("done", -1).forGetter(f -> f.done), UUIDUtil.STRING_CODEC.optionalFieldOf("helper").forGetter(f -> Optional.ofNullable(f.helper)), Codec.STRING.optionalFieldOf("helped_by", "").forGetter(f -> f.name),
                Codec.LONG.optionalFieldOf("about", 0L).forGetter(f -> f.about), Life.CODEC.fieldOf("life").forGetter(f -> new Life(f.job == null ? "" : f.job.id(), f.honour, f.spouse, f.away, f.owes, List.copyOf(f.past), f.pack))).apply(i, (soul, dream, progress, day, done, helper, name, about, life) -> {
            Fate f = new Fate(soul);
            f.dream = Dream.byId(dream);
            f.progress = progress;
            f.day = day;
            f.done = done;
            f.helper = helper.orElse(null);
            f.name = name;
            f.about = about;
            f.job = life.job.isEmpty() ? null : Job.byId(life.job);
            f.honour = life.honour;
            f.spouse = life.spouse;
            f.away = life.away;
            f.owes = life.owes;
            f.past.addAll(life.past);
            f.pack = life.pack;
            return f;
        }));
        final long soul;
        @Nullable
        Dream dream;
        /** 0 to 100, and the day on which it last moved */
        int progress, day = -1;
        /** the day on which the last one came true, or -1 */
        int done = -1;
        /** the player who has helped most lately */
        @Nullable
        UUID helper;
        String name = "";
        /** whom or which place it is about: a soul, or the middle of a place */
        long about;
        /** the trade that they have now, if it is not that of their house */
        @Nullable
        Job job;
        String honour = "";
        /** whom they have married, if it is not somebody of their house */
        long spouse;
        /** game time until which they are gone */
        long away;
        /** something that they keep for the one who helped them */
        String owes = "";
        final List<String> past = new ArrayList<>();
        /** what they look like, for when they are not there */
        int pack;

        Fate(long soul) {
            this.soul = soul;
        }
    }

    private static final SavedDataType<Fates> TYPE = new SavedDataType<>(DragonRealms.id("fates"), Fates::new, Fate.CODEC.listOf().xmap(Fates::new, f -> List.copyOf(f.all.values())), null);
    private final Map<Long, Fate> all = new HashMap<>();

    private Fates() {
    }

    private Fates(List<Fate> fates) {
        for (Fate f : fates) this.all.put(f.soul, f);
    }

    static Fates of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** To read, or null if nothing has happened to them. */
    @Nullable
    static Fate known(ServerLevel level, long soul) {
        return of(level).all.get(soul);
    }

    /** To change something in it. */
    static Fate change(ServerLevel level, long soul) {
        Fates fates = of(level);
        fates.setDirty();
        return fates.all.computeIfAbsent(soul, Fate::new);
    }

    /** Those whom this player has promised to help with a dream of that sort. */
    List<Fate> seekers(UUID player, Dream dream) {
        return this.all.values().stream().filter(f -> f.dream == dream && player.equals(f.helper)).toList();
    }

    /** They look like what they do now. */
    static Guise dress(ServerLevel level, Guise born) {
        Fate f = known(level, born.seed());
        return f == null || f.job == null || f.job == born.job() ? born : born.dressed(f.job);
    }

    /** Out in the world, and nobody at home. */
    static boolean away(ServerLevel level, long soul) {
        Fate f = known(level, soul);
        return f != null && f.away > level.getGameTime();
    }

    static String honour(ServerLevel level, long soul) {
        Fate f = known(level, soul);
        return f == null ? "" : f.honour;
    }

    /** Whom they have married by themselves, or 0. */
    static long spouse(ServerLevel level, long soul) {
        Fate f = known(level, soul);
        return f == null ? 0 : f.spouse;
    }
}
