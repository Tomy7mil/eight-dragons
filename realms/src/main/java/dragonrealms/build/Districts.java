package dragonrealms.build;

import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What part of a city somebody is in. Known from the city itself, without looking at the world. */
public final class Districts {
    private Districts() {
    }

    /**
     * What a point of a place belongs to, and who may be there. May be asked on the server at any time: it never loads chunks nor
     * waits. As long as the drawing of the place is not at hand (some seconds after somebody has come near) everything is
     * {@link Zone#OPEN}, and so it stays in places that are not as they would be drawn.
     */
    public static Zone zone(Realm realm, Vec3 at) {
        Guide guide = Guides.known(realm);
        if (guide == null) return Zone.OPEN;
        BlockPos c = realm.centre();
        // a carpet or a slab under the feet is not the floor
        BlockPos p = new BlockPos(net.minecraft.util.Mth.floor(at.x) - c.getX(), net.minecraft.util.Mth.floor(at.y + 0.51) - c.getY(), net.minecraft.util.Mth.floor(at.z) - c.getZ());
        // one may look at what is for sale, and live in what one has bought
        for (Dwelling home : guide.homes) if (home.has(p)) return new Zone(Access.PUBLIC, "home");
        return guide.zone(p.getX(), p.getY(), p.getZ());
    }

    /** Inside the walls of a city, from its cellars to its towers. Not in the open around it, nor in the sewer under it. */
    public static boolean walled(Realm realm, Vec3 at) {
        if (!realm.kind().walled()) return false;
        double y = at.y - realm.centre().getY();
        return y > CityShape.DEEP && y < 100 && CityShape.past(realm.kind(), realm.seed(), at.x - realm.centre().getX() - 0.5, at.z - realm.centre().getZ() - 0.5) < 0;
    }

    /** where one stands in the first cell of the prison, or null if the place has none */
    @Nullable
    public static BlockPos cell(Realm realm) {
        return realm.kind().walled() ? CityShape.at(realm, CityShape.CELL_SIDE, CityShape.CELL_DOWN, CityShape.CELL_OUT + CityShape.shift(realm.kind())) : null;
    }

    /** Points of a place that not everybody has to know, in the world; all of them are null as long as the map of the place is not at hand, and where there is no such thing. */
    @Nullable
    private static BlockPos point(Realm realm, java.util.function.Function<Guide, BlockPos> which) {
        Guide guide = Guides.known(realm);
        BlockPos at = guide == null ? null : which.apply(guide);
        return at == null ? null : at.offset(realm.centre());
    }

    /** in the hall of the thieves' guild, under cities and capitals that were built since version 19 */
    @Nullable
    public static BlockPos den(Realm realm) {
        return point(realm, g -> g.den);
    }

    /** before the ivy, outside the walls */
    @Nullable
    public static BlockPos ivy(Realm realm) {
        return point(realm, g -> g.ivy);
    }

    /** where the sewer comes out in the fields */
    @Nullable
    public static BlockPos sewer(Realm realm) {
        return point(realm, g -> g.sewer);
    }

    /** where the tunnel of the smugglers comes out in the fields */
    @Nullable
    public static BlockPos tunnel(Realm realm) {
        return point(realm, g -> g.tunnel);
    }

    /** in the vault of the palace or the castle */
    @Nullable
    public static BlockPos vault(Realm realm) {
        return point(realm, g -> g.vault);
    }

    /** the middle of the sand of the arena of a capital */
    @Nullable
    public static BlockPos arena(Realm realm) {
        return point(realm, g -> g.arena);
    }

    /** Where people train and spar: the middle of the yard, with free ground around; in places from before version 20 the open ground before the guards. */
    @Nullable
    public static BlockPos yard(Realm realm) {
        return point(realm, g -> g.yard);
    }

    /** Where parties gather, load their beasts and come back: the caravan yard, or else a place beside the road where it leaves. */
    @Nullable
    public static BlockPos caravan(Realm realm) {
        return point(realm, g -> g.caravan);
    }

    /** Where the envoys of others are received: under a roof, in the hall for them or in that of whoever rules. */
    @Nullable
    public static BlockPos envoys(Realm realm) {
        return point(realm, g -> g.envoys);
    }

    /** where the roads of a place end, the first one is the most used; empty as long as its map is not at hand */
    public static java.util.List<BlockPos> roads(Realm realm) {
        Guide guide = Guides.known(realm);
        return guide == null ? java.util.List.of() : guide.roads.stream().map(p -> p.offset(realm.centre())).toList();
    }

    /** the middles of its squares, the main one first */
    public static java.util.List<BlockPos> squares(Realm realm) {
        Guide guide = Guides.known(realm);
        return guide == null ? java.util.List.of(realm.centre().above()) : guide.squares.stream().map(p -> p.offset(realm.centre())).toList();
    }

    /** before the doors of all buildings of a kind, as in {@code building.dragon_realms.<id>}: tavern, smithy, temple, training_yard, granary... */
    public static java.util.List<BlockPos> doors(Realm realm, String id) {
        Guide guide = Guides.known(realm);
        return guide == null ? java.util.List.of() : guide.lodges.stream().filter(l -> l.id().equals(id) && l.door() != null).map(l -> l.door().offset(realm.centre())).toList();
    }

    /** In the palace of a city, its garden and its vault. */
    public static boolean palace(Realm realm, Vec3 at) {
        if (Places.fresh(realm.seed())) return building(realm, at, "palace", "court", "keep");
        return switch (realm.kind()) {
            case CITY -> within(realm, at, -80, -21, -37, 21);
            case KINGDOM -> within(realm, at, -46, -150, 46, -58);
            default -> false;
        };
    }

    /** In the cathedral or the black temple of a city, from the crypt to the bells. */
    public static boolean temple(Realm realm, Vec3 at) {
        if (Places.fresh(realm.seed())) return building(realm, at, "temple");
        return switch (realm.kind()) {
            case CITY -> within(realm, at, -20, -84, 20, -22);
            // the side is counted from the right of who looks out of the gate: the temple stands at the left hand of the castle
            case KINGDOM -> within(realm, at, 28, -49, 92, -8);
            default -> false;
        };
    }

    /** on the plot of one of these, as far as the map of the place is at hand */
    private static boolean building(Realm realm, Vec3 at, String... ids) {
        Guide guide = realm.kind().walled() ? Guides.known(realm) : null;
        if (guide == null) return false;
        BlockPos p = BlockPos.containing(at).subtract(realm.centre());
        for (Guide.Lodge l : guide.lodges) for (String id : ids) if (l.id().equals(id)) {
            int a = l.side(p.getX(), p.getZ()), b = l.deep(p.getX(), p.getZ());
            if (a >= 0 && b >= 0 && a < l.w() && b < l.d() && p.getY() - l.y() > -14 && p.getY() - l.y() < 60) return true;
        }
        return false;
    }

    /** @param side0 to the right of somebody who looks out of the gate @param out0 from the centre */
    private static boolean within(Realm realm, Vec3 at, int side0, int out0, int side1, int out1) {
        var out = CityShape.gate(realm.seed());
        var right = out.getClockWise();
        double x = at.x - realm.centre().getX() - 0.5, z = at.z - realm.centre().getZ() - 0.5, y = at.y - realm.centre().getY();
        double side = x * right.getStepX() + z * right.getStepZ(), away = x * out.getStepX() + z * out.getStepZ();
        return y > CityShape.DEEP - 4 && y < 120 && side >= side0 && side <= side1 && away >= out0 && away <= out1;
    }
}
