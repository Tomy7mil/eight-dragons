package dragonrealms.faith;

import dragonheroes.Race;
import dragonrealms.faith.mob.Knight;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How the rest of the mod asks for those who fight for a faith. */
public final class Knights {
    private Knights() {
    }

    /**
     * A new one for a spot with {@link dragonrealms.realm.Job#KNIGHT}: of the faith of the place, with the shape of the god of that lineage if it is an old one.
     * In a city, now and then, the one who commands them, if there is none. It still has to be put at its place ({@code snapTo}) and added to the world; it guards the point where it touches the floor.
     */
    public static Knight create(ServerLevel level, Realm realm, Race race) {
        boolean commands = realm.kind().walled() && realm.faith() != Faith.OLD && level.getRandom().nextInt(4) == 0
                && level.getEntitiesOfClass(Knight.class, AABB.ofSize(Vec3.atCenterOf(realm.centre()), realm.kind().radius * 2, 160, realm.kind().radius * 2), k -> k.order.commands && k.crusade() == null).isEmpty();
        return create(level, Knight.Order.of(realm.faith(), commands), realm, race);
    }

    /** The one who commands: for the steps of a cathedral or of a black temple. */
    public static Knight commander(ServerLevel level, Realm realm, Race race) {
        return create(level, Knight.Order.of(realm.faith(), true), realm, race);
    }

    public static Knight create(ServerLevel level, Knight.Order order, @org.jspecify.annotations.Nullable Realm realm, Race race) {
        Knight knight = FaithContent.KNIGHTS.get(order).get().create(level, EntitySpawnReason.STRUCTURE);
        knight.enlist(realm, race);
        return knight;
    }

    /** how many days a place mourns one of them before another one comes */
    private static final long MOURNING = 3 * 24000L;

    /**
     * All that a spot with {@link dragonrealms.realm.Job#KNIGHT} needs: called once a second while it is loaded, it brings its knight when somebody is near, and another one some days after that one has died.
     */
    public static void tend(ServerLevel level, SpotBlockEntity spot) {
        Realm realm = spot.realm();
        if (realm == null || !level.areEntitiesLoaded(ChunkPos.pack(spot.getBlockPos()))) return;
        if (spot.person != null && level.getEntity(spot.person) instanceof Knight knight && knight.isAlive()) return;
        BlockPos at = spot.getBlockPos();
        if (spot.emptySince != 0 && level.getGameTime() - spot.emptySince < MOURNING || !level.hasNearbyAlivePlayer(at.getX(), at.getY(), at.getZ(), 80)) return;
        Knight knight = create(level, realm, spot.race());
        knight.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        if (!level.addFreshEntity(knight)) return;
        knight.keep(at);
        spot.person = knight.getUUID();
        spot.emptySince = 0;
        spot.setChanged();
    }

    /** The one of that spot has died. */
    public static void fallen(ServerLevel level, BlockPos post) {
        if (!level.isLoaded(post) || !(level.getBlockEntity(post) instanceof SpotBlockEntity spot) || spot.job() != Job.KNIGHT) return;
        spot.person = null;
        spot.emptySince = level.getGameTime();
        spot.setChanged();
    }
}
