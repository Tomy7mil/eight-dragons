package dragonrealms.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The places that somebody has been to, and what each of them thinks of every player. One for each dimension. */
public class Realms extends SavedData {
    /**
     * @param regard from -100 (enemy) to 100 (friend)
     * @param bounty emeralds that the guards ask for what one did; over 0 they come for that player
     * @param leave  game time until which the player may be inside the walls of a city
     * @param crime  game time of the last thing that became known, 0 if never
     * @param since  game time until which the place has already forgiven, see {@link Pardon}
     * @param pass   game time until which the player is suffered in the streets and the public houses, whatever they did
     */
    public record Standing(int regard, int bounty, long leave, long crime, long since, long pass) {
        public static final Standing STRANGER = new Standing(0, 0, 0, 0, 0, 0);
        static final Codec<Standing> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("regard").forGetter(Standing::regard), Codec.INT.fieldOf("bounty").forGetter(Standing::bounty),
                Codec.LONG.fieldOf("leave").forGetter(Standing::leave), Codec.LONG.optionalFieldOf("crime", 0L).forGetter(Standing::crime), Codec.LONG.optionalFieldOf("since", 0L).forGetter(Standing::since),
                Codec.LONG.optionalFieldOf("pass", 0L).forGetter(Standing::pass)).apply(i, Standing::new));

        public Standing withRegard(int regard) {
            return new Standing(Math.clamp(regard, -100, 100), this.bounty, this.leave, this.crime, this.since, this.pass);
        }

        public Standing withBounty(int bounty) {
            return new Standing(this.regard, Math.clamp(bounty, 0, 9999), this.leave, this.crime, this.since, this.pass);
        }

        public Standing withLeave(long leave) {
            return new Standing(this.regard, this.bounty, leave, this.crime, this.since, this.pass);
        }

        public Standing withPass(long pass) {
            return new Standing(this.regard, this.bounty, this.leave, this.crime, this.since, pass);
        }

        /** Something has become known at this time: from now on the days count again. */
        public Standing guilty(long time) {
            return new Standing(this.regard, this.bounty, 0, time, time, 0);
        }
    }

    private record Entry(Realm realm, Map<UUID, Standing> standings) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(Realm.CODEC.fieldOf("realm").forGetter(Entry::realm),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Standing.CODEC).xmap(m -> (Map<UUID, Standing>) new HashMap<>(m), m -> m).fieldOf("standings").forGetter(Entry::standings)).apply(i, Entry::new));
    }

    private static final Codec<Realms> CODEC = Entry.CODEC.listOf().xmap(Realms::new, r -> List.copyOf(r.entries.values()));
    public static final SavedDataType<Realms> TYPE = new SavedDataType<>(DragonRealms.id("realms"), Realms::new, CODEC, null);

    private final Map<BlockPos, Entry> entries = new HashMap<>();
    /** game time when somebody last asked */
    private long time;

    public Realms() {
    }

    private Realms(List<Entry> entries) {
        for (Entry entry : entries) this.entries.put(entry.realm.centre(), entry);
    }

    public static Realms of(ServerLevel level) {
        Realms realms = level.getDataStorage().computeIfAbsent(TYPE);
        realms.time = level.getGameTime();
        return realms;
    }

    /** A spot tells which place it belongs to. */
    public void meet(Realm realm) {
        if (this.entries.containsKey(realm.centre())) return;
        this.entries.put(realm.centre(), new Entry(realm, new HashMap<>()));
        this.setDirty();
    }

    public List<Realm> all() {
        return new ArrayList<>(this.entries.values().stream().map(Entry::realm).toList());
    }

    /** The place that this point belongs to, the closest one if several do. */
    @Nullable
    public Realm at(Vec3 pos) {
        Realm best = null;
        for (Entry entry : this.entries.values())
            if (entry.realm.contains(pos) && (best == null || pos.distanceToSqr(Vec3.atCenterOf(entry.realm.centre())) < pos.distanceToSqr(Vec3.atCenterOf(best.centre())))) best = entry.realm;
        return best;
    }

    public Standing standing(Realm realm, Player player) {
        Entry entry = this.entries.get(realm.centre());
        Standing s = entry == null ? null : entry.standings.get(player.getUUID());
        if (s == null) return Standing.STRANGER;
        Standing now = Pardon.now(s, this.time);
        if (now != s) {
            entry.standings.put(player.getUUID(), now);
            this.setDirty();
            forgiven(realm, player, s, now);
        }
        return now;
    }

    public void set(Realm realm, Player player, Standing standing) {
        this.meet(realm);
        Standing before = this.entries.get(realm.centre()).standings.put(player.getUUID(), standing);
        this.setDirty();
        if (before != null) forgiven(realm, player, before, standing);
    }

    private static void forgiven(Realm realm, Player player, Standing before, Standing now) {
        if (player instanceof net.minecraft.server.level.ServerPlayer who && !Pardon.welcome(before) && Pardon.welcome(now)) dragonrealms.crime.Law.forgiven(who, realm);
    }
}
