package dragonrealms.faith;

import dragonrealms.DragonRealms;
import dragonrealms.faith.block.Fitting;
import dragonrealms.faith.block.ShrineEntity;
import dragonrealms.faith.mob.Sign;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The services: mass at sunset, black mass at midnight, and the song of the old ones at dawn. Called by every altar that is loaded. */
public final class Rites {
    private static final int LASTS = 1200;

    private Rites() {
    }

    private static int begins(Faith faith) {
        return faith == Faith.CATHOLIC ? 12000 : faith == Faith.SATANIC ? 18000 : 23500;
    }

    public static void tick(ServerLevel level, ShrineEntity altar, Faith faith) {
        if ((level.getGameTime() + altar.getBlockPos().hashCode()) % 20 == 0 && altar.service < 0 && FaithConfig.SERVICES.get()) {
            int since = Math.floorMod(Devotions.timeOfDay(level) - begins(faith), 24000);
            // it needs a place with people, somebody close enough to see it, and that no other altar of the place is first
            if (since < 60 && level.hasNearbyAlivePlayer(altar.getBlockPos().getX(), altar.getBlockPos().getY(), altar.getBlockPos().getZ(), 64) && Realms.of(level).at(Vec3.atCenterOf(altar.getBlockPos())) instanceof Realm realm && realm.faith() == faith) begin(level, altar, faith);
        }
        if (altar.service >= 0) serve(level, altar, faith);
    }

    /** Starts it now, whatever the hour. */
    public static void begin(ServerLevel level, ShrineEntity altar, Faith faith) {
        altar.service = 0;
        altar.forget();
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(Vec3.atCenterOf(altar.getBlockPos())) < 96 * 96) Devotions.whisper(player, "service." + faith.id());
        for (BlockPos p : BlockPos.betweenClosed(altar.getBlockPos().offset(-24, -8, -24), altar.getBlockPos().offset(24, 24, 24)))
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof Fitting f && f.role == dragonrealms.faith.block.Role.BELL && level.getBlockEntity(p) instanceof ShrineEntity bell) bell.ring(6);
    }

    private static void serve(ServerLevel level, ShrineEntity altar, Faith faith) {
        int t = altar.service++;
        BlockPos pos = altar.getBlockPos();
        Vec3 at = Vec3.atBottomCenterOf(pos);
        Direction front = altar.getBlockState().getValue(Fitting.FACING);
        if (t > LASTS) {
            altar.service = -1;
            altar.forget();
            end(level, pos, faith);
            return;
        }
        if (t % 40 == 0) gather(level, altar, front, faith);
        if (t % 100 == 20) {
            Vec3 floor = at.add(front.getStepX() * 2.6, 0, front.getStepZ() * 2.6);
            Sign.put(level, faith == Faith.SATANIC ? Sign.Kind.PENTAGRAM : faith == Faith.OLD ? Sign.Kind.RUNE : Sign.Kind.PRAYER, faith, null, floor, faith == Faith.SATANIC ? 2.2 : 1.8, 0, 200, 110);
        }
        if (t % 10 == 0) {
            double a = level.getRandom().nextDouble() * Math.PI * 2, r = 1 + level.getRandom().nextDouble() * 5;
            level.sendParticles(faith == Faith.CATHOLIC ? ParticleTypes.END_ROD : faith == Faith.SATANIC ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.FIREFLY, at.x + Math.cos(a) * r, at.y + 0.6, at.z + Math.sin(a) * r, 3, 0.5, 0.6, 0.5, 0.01);
        }
        // three voices that answer each other
        if (t % 30 == 0) {
            float[] tune = faith == Faith.CATHOLIC ? new float[]{0.75F, 0.84F, 1, 0.94F, 0.84F, 0.75F, 0.67F, 0.75F} : faith == Faith.SATANIC ? new float[]{0.5F, 0.53F, 0.5F, 0.6F, 0.56F, 0.53F, 0.5F, 0.71F} : new float[]{0.67F, 1, 0.89F, 0.75F, 0.67F, 0.6F, 0.67F, 0.5F};
            float pitch = tune[t / 30 % tune.length];
            level.playSound(null, pos, (faith == Faith.SATANIC ? SoundEvents.NOTE_BLOCK_DIDGERIDOO : faith == Faith.OLD ? SoundEvents.NOTE_BLOCK_FLUTE : SoundEvents.NOTE_BLOCK_CHIME).value(), SoundSource.BLOCKS, 1.2F, pitch);
            if (t % 60 == 0) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.7F, pitch);
        }
    }

    private static List<Mob> people(ServerLevel level, BlockPos pos, Faith faith) {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(40, 12, 40), m -> m instanceof Person p && p.awake() && m.getTarget() == null && p.realm() != null && p.realm().faith() == faith);
    }

    /** Where people can kneel in front of the altar, the best ones first: a free spot on the floor, seen from the altar, that leaves the aisle open. */
    private static List<BlockPos> places(ServerLevel level, BlockPos altar, Direction front) {
        List<BlockPos> out = new ArrayList<>();
        Direction side = front.getClockWise();
        Vec3 eye = Vec3.atCenterOf(altar.relative(front)).add(0, 1.2, 0);
        for (int row = 3; row <= 15 && out.size() < 30; row++) for (int k = 0; k < 10; k++) {
            int s = (k / 2 + 1) * (k % 2 == 0 ? 1 : -1);
            BlockPos at = stand(level, altar.relative(front, row).relative(side, s));
            if (at != null && level.clip(new ClipContext(eye, Vec3.atBottomCenterOf(at).add(0, 1.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS) out.add(at);
        }
        return out;
    }

    /** That spot, or the one a little over or under it where one can stand. */
    @Nullable
    private static BlockPos stand(ServerLevel level, BlockPos at) {
        for (int dy : new int[]{0, -1, -2, 1, -3}) {
            BlockPos p = at.above(dy);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) return p;
        }
        return null;
    }

    /** The priest at the altar and everybody else at a place of their own until it is over. */
    private static void gather(ServerLevel level, ShrineEntity altar, Direction front, Faith faith) {
        BlockPos pos = altar.getBlockPos();
        if (altar.places == null) altar.places = places(level, pos, front);
        for (Mob mob : people(level, pos, faith)) {
            Job job = ((Person) mob).job();
            if (job.fights) continue;
            BlockPos place;
            if (job == Job.PRIEST && (altar.priest == null || altar.priest.equals(mob.getUUID()))) {
                altar.priest = mob.getUUID();
                BlockPos behind = stand(level, pos.relative(front.getOpposite())), before = stand(level, pos.relative(front));
                place = behind != null ? behind : before != null ? before : pos.relative(front.getClockWise(), 2);
            } else {
                place = altar.seats.get(mob.getUUID());
                if (place == null) {
                    if (altar.places.isEmpty()) continue;
                    altar.seats.put(mob.getUUID(), place = altar.places.removeFirst());
                }
            }
            if (mob instanceof Worshipper one) one.worship(pos, place, 60);
            else {
                if (!place.closerToCenterThan(mob.position(), 2)) mob.getNavigation().moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, 0.8);
                mob.getLookControl().setLookAt(Vec3.atCenterOf(pos));
            }
        }
    }

    private static void end(ServerLevel level, BlockPos pos, Faith faith) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(16, 8, 16))) {
            Devotion d = Devotion.of(player);
            if (d.faith() != null && d.faith() != faith) continue;
            if (faith == Faith.SATANIC && d.faith() == null) continue;
            Devotions.bless(player, faith, 12000);
            Devotions.add(player, 10);
            Devotions.whisper(player, "service.end." + faith.id());
            if (faith == Faith.SATANIC) net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), new net.minecraft.world.item.ItemStack(FaithContent.seal(faith)));
            FaithContent.award(player, "service");
        }
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1, faith == Faith.SATANIC ? 0.6F : 1);
    }

    static String key(String key) {
        return "message." + DragonRealms.ID + "." + key;
    }
}
