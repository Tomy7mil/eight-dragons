package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Houses that can be bought: furnished, with a sign at the door. Some of them stand empty in every town and city. */
public final class Homes extends SavedData {
    /**
     * @param index  of the house in its place; it never changes
     * @param door   where one stands before it
     * @param inside where one stands behind the door
     * @param beds   the feet of all beds
     * @param free   blocks of floor where something can still be put, a cradle for instance
     * @param price  in emeralds
     * @param size   cottage, house or manor
     */
    public record Home(int index, BlockPos door, BlockPos inside, List<BlockPos> beds, List<BlockPos> free, BlockPos from, BlockPos to, int price, String size) {
        static final Codec<Home> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("index").forGetter(Home::index), BlockPos.CODEC.fieldOf("door").forGetter(Home::door), BlockPos.CODEC.fieldOf("inside").forGetter(Home::inside),
                BlockPos.CODEC.listOf().fieldOf("beds").forGetter(Home::beds), BlockPos.CODEC.listOf().fieldOf("free").forGetter(Home::free), BlockPos.CODEC.fieldOf("from").forGetter(Home::from), BlockPos.CODEC.fieldOf("to").forGetter(Home::to),
                Codec.INT.fieldOf("price").forGetter(Home::price), Codec.STRING.fieldOf("size").forGetter(Home::size)).apply(i, Home::new));

        private static Home of(Dwelling d, BlockPos by) {
            return new Home(d.index(), d.door().offset(by), d.inside().offset(by), d.beds().stream().map(p -> p.offset(by)).toList(), d.free().stream().map(p -> p.offset(by)).toList(), d.from().offset(by), d.to().offset(by), d.price(), d.size());
        }

        public boolean has(BlockPos p) {
            return p.getX() >= this.from.getX() && p.getX() <= this.to.getX() && p.getY() >= this.from.getY() && p.getY() <= this.to.getY() && p.getZ() >= this.from.getZ() && p.getZ() <= this.to.getZ();
        }
    }

    /** one that belongs to a player */
    public record Owned(Realm realm, UUID owner, String name, Home home) {
        static final Codec<Owned> CODEC = RecordCodecBuilder.create(i -> i.group(Realm.CODEC.fieldOf("realm").forGetter(Owned::realm), UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Owned::owner), Codec.STRING.fieldOf("name").forGetter(Owned::name), Home.CODEC.fieldOf("home").forGetter(Owned::home)).apply(i, Owned::new));
    }

    private static final Codec<Homes> CODEC = Owned.CODEC.listOf().xmap(Homes::new, h -> List.copyOf(h.owned));
    private static final SavedDataType<Homes> TYPE = new SavedDataType<>(DragonRealms.id("homes"), Homes::new, CODEC, null);
    private final List<Owned> owned = new ArrayList<>();

    Homes() {
    }

    private Homes(List<Owned> owned) {
        this.owned.addAll(owned);
    }

    private static Homes known(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** What is for sale in a place. Empty as long as its map is not at hand, some seconds after somebody has come near. */
    public static List<Home> free(ServerLevel level, Realm realm) {
        List<Home> all = new ArrayList<>();
        for (Home home : all(realm)) if (owner(level, realm, home.index) == null) all.add(home);
        return all;
    }

    /** all houses of a place that are for sale or have been, in the coordinates of the world */
    private static List<Home> all(Realm realm) {
        Guide guide = Guides.known(realm);
        return guide == null ? List.of() : guide.homes.stream().map(h -> Home.of(h, realm.centre())).toList();
    }

    /** Gives a house to a player, with all that is in it. Who pays what is up to others. @return whether it was free */
    public static boolean claim(ServerLevel level, Realm realm, UUID player, int index) {
        if (owner(level, realm, index) != null) return false;
        for (Home home : all(realm)) if (home.index == index) {
            ServerPlayer buyer = level.getServer().getPlayerList().getPlayer(player);
            Homes homes = known(level);
            homes.owned.add(new Owned(realm, player, buyer == null ? "" : buyer.getGameProfile().name(), home));
            homes.setDirty();
            for (BlockPos p : BlockPos.betweenClosed(home.from, home.to)) if (level.isLoaded(p)) {
                BlockEntity entity = level.getBlockEntity(p);
                if (entity instanceof Container) entity.removeData(Builds.OWNED);
            }
            sign(level, realm, home);
            return true;
        }
        return false;
    }

    /** Gives a house back: it is for sale again. */
    public static boolean leave(ServerLevel level, Realm realm, UUID player, int index) {
        Homes homes = known(level);
        for (Owned o : homes.owned) if (o.home.index == index && o.owner.equals(player) && o.realm.centre().equals(realm.centre())) {
            homes.owned.remove(o);
            homes.setDirty();
            sign(level, realm, o.home);
            return true;
        }
        return false;
    }

    @Nullable
    public static UUID owner(ServerLevel level, Realm realm, int index) {
        for (Owned o : known(level).owned) if (o.home.index == index && o.realm.centre().equals(realm.centre())) return o.owner;
        return null;
    }

    /** the houses of a player in this world */
    public static List<Owned> of(ServerLevel level, UUID player) {
        return known(level).owned.stream().filter(o -> o.owner.equals(player)).toList();
    }

    /** the house of a player that this block is in, or null */
    @Nullable
    public static Owned at(ServerLevel level, BlockPos pos) {
        for (Owned o : known(level).owned) if (o.home.has(pos)) return o;
        return null;
    }

    /** what is written at the door */
    static String words(ServerLevel level, Realm realm, int index) {
        for (Owned o : known(level).owned) if (o.home.index == index && o.realm.centre().equals(realm.centre())) return "home:" + index + ":" + o.name;
        return "sale:" + index;
    }

    private static void sign(ServerLevel level, Realm realm, Home home) {
        for (BlockPos p : BlockPos.betweenClosed(home.door.offset(-6, -1, -6), home.door.offset(6, 5, 6))) if (level.isLoaded(p) && level.getBlockEntity(p) instanceof WayEntity way && Dwelling.index(way.text()) == home.index) way.write(realm, words(level, realm, home.index), List.of());
    }
}
