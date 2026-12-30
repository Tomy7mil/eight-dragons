package dragonaether.portal;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.Learnt;
import dragonaether.mob.Aurochs;
import dragonaether.mob.Cowling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Going through: where one comes out, and who comes along. One step in the Aether is eight in the Overworld, as in the Nether. */
public final class Crossing {
    /** how far beasts of a player may be to follow */
    private static final double NEAR = 20;
    /** how far around the right place a portal that is there already is taken */
    private static final int ABOVE = 128, BELOW = 24;

    private Crossing() {
    }

    /** Lights a frame, if there is one around and this is a world in which it works. @return whether it burns */
    public static boolean light(ServerLevel level, BlockPos pos, Direction.Axis first) {
        if (level.dimension() != Level.OVERWORLD && !DragonAether.here(level)) return false;
        SnowFrame frame = SnowFrame.around(level, pos, first);
        if (frame == null || frame.lit(level)) return false;
        frame.light(level);
        Doors.of(level.getServer()).add(level, frame);
        level.playSound(null, frame.middle(), Content.PORTAL_OPEN.get(), SoundSource.BLOCKS, 1.6F, 1);
        Vec3 at = Vec3.atCenterOf(frame.middle());
        boolean x = frame.wide() == Direction.Axis.X;
        level.sendParticles(Content.WHIRL.get(), at.x, at.y, at.z, 30 * frame.width(), x ? frame.width() * 0.4 : 0.3, frame.height() * 0.4, x ? 0.3 : frame.width() * 0.4, 0.05);
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(at) < 24 * 24) Learnt.lit(player);
        return true;
    }

    /** The world to which a door leads from here, or null. */
    static @Nullable ServerLevel other(ServerLevel level) {
        return DragonAether.here(level) ? level.getServer().getLevel(Level.OVERWORLD) : level.dimension() == Level.OVERWORLD ? level.getServer().getLevel(DragonAether.AETHER) : null;
    }

    /** Which place over there is this one here. */
    static BlockPos goal(ServerLevel level, ServerLevel there, Entity entity) {
        double scale = DimensionType.getTeleportationScale(level.dimensionType(), there.dimensionType());
        return there.getWorldBorder().clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
    }

    static int range(ServerLevel there) {
        return DragonAether.here(there) ? BELOW : ABOVE;
    }

    static @Nullable TeleportTransition of(ServerLevel level, Entity entity, BlockPos pos) {
        // monsters stay where they are; only the people of the Aether and their cattle may lose their way
        if (entity instanceof Enemy && !(entity instanceof Cowling) && !(entity instanceof Aurochs)) return null;
        boolean up = DragonAether.here(level);
        ServerLevel there = other(level);
        if (there == null) return null;
        BlockPos to = goal(level, there, entity);
        Doors doors = Doors.of(level.getServer());
        Doors.Door door = doors.closest(there, to, range(there));
        ServerPlayer player = entity instanceof ServerPlayer p ? p : entity.getFirstPassenger() instanceof ServerPlayer p ? p : null;
        SnowFrame out;
        if (door != null) out = door.frame();
        else {
            // only somebody who has a reason to go opens a new one
            if (player == null) return null;
            Search found = Ahead.found(player, there);
            out = found != null ? Landing.build(there, found) : Landing.build(there, to, level.getBlockState(pos).getOptionalValue(AetherPortalBlock.AXIS).orElse(Direction.Axis.X));
            doors.add(there, out);
        }
        Vec3 at = place(there, out, entity);
        Direction front = front(there, out);
        List<Mob> pack = player == null ? List.of() : pack(level, player);
        return new TeleportTransition(there, at, Vec3.ZERO, front.toYRot(), 0, TeleportTransition.PLACE_PORTAL_TICKET.then(e -> {
            if (player == null || e != player && e.getFirstPassenger() == null) return;
            there.playSound(null, at.x, at.y, at.z, Content.PORTAL_CROSS.get(), SoundSource.PLAYERS, 1, 1);
            there.getServer().execute(() -> {
                follow(there, pack, at, front);
                if (player.level() == there && !up) Learnt.arrive(player, out);
            });
        }));
    }

    /** In the light; what is too big for it, in front of it. */
    private static Vec3 place(ServerLevel level, SnowFrame frame, Entity entity) {
        double half = (frame.width() - 1) / 2.0;
        Vec3 low = Vec3.atBottomCenterOf(frame.corner()), middle = frame.wide() == Direction.Axis.X ? low.add(half, 0, 0) : low.add(0, 0, half);
        float wide = entity.getBbWidth();
        if (wide <= frame.width() - 0.1 && entity.getBbHeight() <= frame.height()) {
            // two who go through at the same time come out side by side, not inside of each other
            Vec3 along = frame.wide() == Direction.Axis.X ? new Vec3(1, 0, 0) : new Vec3(0, 0, 1);
            double edge = frame.width() / 2.0 - Math.max(0.35, wide / 2 + 0.05);
            for (double k : new double[]{0, edge, -edge}) {
                Vec3 at = middle.add(along.scale(k));
                if (level.getEntitiesOfClass(LivingEntity.class, entity.getDimensions(entity.getPose()).makeBoundingBox(at).deflate(0.02), e -> e != entity && e.isAlive()).isEmpty()) return at;
            }
            return middle;
        }
        Direction front = front(level, frame);
        for (Direction side : new Direction[]{front, front.getOpposite()}) for (int up = 0; up < 4; up++) {
            Vec3 at = middle.add(side.getUnitVec3().scale(wide / 2 + 1)).add(0, up, 0);
            if (level.noCollision(entity.getDimensions(entity.getPose()).makeBoundingBox(at).deflate(0.1))) return at;
        }
        return middle;
    }

    /** Three steps in front of a door, a bit to one side: there somebody can wait without being in the way. */
    static BlockPos before(ServerLevel level, SnowFrame frame) {
        BlockPos low = frame.at(frame.width() / 2, 0);
        Direction front = level.isLoaded(low) ? front(level, frame) : Direction.fromAxisAndDirection(frame.thin(), Direction.AxisDirection.POSITIVE);
        return low.relative(front, 3).relative(front.getClockWise(), 2);
    }

    /** The side with more room. */
    static Direction front(ServerLevel level, SnowFrame frame) {
        Direction front = Direction.fromAxisAndDirection(frame.thin(), Direction.AxisDirection.POSITIVE);
        BlockPos low = frame.at(frame.width() / 2, 0);
        return free(level, low.relative(front, 2)) >= free(level, low.relative(front, -2)) ? front : front.getOpposite();
    }

    private static int free(ServerLevel level, BlockPos at) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 2, 1))) if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) n++;
        // firm ground is worth more than air
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, -1, 1))) if (level.getBlockState(p).isSolidRender()) n += 3;
        return n;
    }

    /** The beasts that go with a player: tame, awake, not told to stay, and not carrying somebody else. Companions find their own way. */
    private static List<Mob> pack(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(NEAR), m -> m.isAlive() && m instanceof OwnableEntity pet && pet.getOwner() == player && !m.isPassenger() && !m.isVehicle() && !m.isLeashed() && !m.isSleeping()
                && !(m instanceof TamableAnimal t && t.isOrderedToSit()) && !m.getType().toString().contains("companion"));
    }

    private static void follow(ServerLevel level, List<Mob> pack, Vec3 to, Direction front) {
        int i = 0;
        for (Mob mob : pack) {
            if (mob.isRemoved()) continue;
            Vec3 side = front.getClockWise().getUnitVec3().scale(((i & 1) == 0 ? 1 : -1) * (1.5 + i / 2 * 2)), at = to.add(side).add(front.getUnitVec3().scale(2 + mob.getBbWidth() * 0.6));
            for (int up = 0; up < 6 && !level.noCollision(mob.getDimensions(mob.getPose()).makeBoundingBox(at).deflate(0.05)); up++) at = at.add(0, 1, 0);
            // no firm ground out there: next to its master
            if (level.noCollision(new AABB(at, at).inflate(0.4, 0, 0.4).expandTowards(0, -3, 0))) at = to;
            mob.getNavigation().stop();
            mob.setPortalCooldown();
            mob.teleport(new TeleportTransition(level, at, Vec3.ZERO, front.toYRot(), 0, TeleportTransition.DO_NOTHING));
            i++;
        }
    }
}
