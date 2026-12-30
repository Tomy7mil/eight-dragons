package dragondeep.portal;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragondeep.Learnt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Going through: who is let in, where one comes out, and who comes along. */
public final class Crossing {
    /** how far beasts of a player may be to follow */
    private static final double NEAR = 20;

    private Crossing() {
    }

    static @Nullable TeleportTransition of(ServerLevel level, Entity entity, BlockPos pos) {
        // what lives there stays there, and the other way round
        if (entity instanceof Enemy) return null;
        Gates gates = Gates.of(level.getServer());
        boolean up = DragonDeep.here(level);
        Gates.Gate gate = up ? gates.below(pos) : gates.above(level.dimension().identifier().toString(), pos);
        ServerLevel there = level.getServer().getLevel(up && gate != null ? ResourceKey.create(Registries.DIMENSION, Identifier.parse(gate.world)) : DragonDeep.ECHO);
        if (gate == null || there == null) return null;
        if (!up && gate.below == null) {
            gate.below = Umbral.build(there, gate.above.middle(), Direction.Axis.X);
            gates.setDirty();
        }
        Frame out = up ? gate.above : gate.below;
        if (out == null) return null;
        ServerPlayer player = entity instanceof ServerPlayer p ? p : entity.getFirstPassenger() instanceof ServerPlayer p ? p : null;
        for (BlockPos p : List.of(out.at(1, 1), out.at(out.width() - 2, 1))) there.getChunk(p);
        // somebody has made that world anew, and the yard has gone with the old one
        if (!up && !out.stands(there)) {
            out = gate.below = Umbral.build(there, gate.above.middle(), Direction.Axis.X);
            gates.setDirty();
        }
        // whatever happened to it: there is light in the frame again before somebody comes
        if (!out.open(there)) out.fill(there);
        Out to = out(there, out, entity);
        List<Mob> pack = player == null ? List.of() : pack(level, player);
        float yaw = to.front.toYRot();
        return new TeleportTransition(there, to.at, Vec3.ZERO, yaw, 0, TeleportTransition.PLACE_PORTAL_TICKET.then(e -> {
            if (player == null || e != player && e.getFirstPassenger() == null) return;
            there.playSound(null, to.at.x, to.at.y, to.at.z, Content.PORTAL_CROSS.get(), SoundSource.PLAYERS, 1, 1);
            there.getServer().execute(() -> {
                follow(there, pack, to);
                if (player.level() == there && !up) Learnt.arrive(player, gate);
            });
        }));
    }

    /** Through a door without walking up to it. */
    public static void send(ServerPlayer player, Gates.Gate gate) {
        BlockPos light = (DragonDeep.here(player.level()) ? gate.below : gate.above).middle();
        TeleportTransition way = of(player.level(), player, light);
        if (way == null) return;
        player.setPortalCooldown();
        player.teleport(way);
    }

    private record Out(Vec3 at, Direction front) {
    }

    /** In the light itself, on the lower edge of the frame, where nothing can be built; what is too big for that, in front of it. */
    private static Out out(ServerLevel level, Frame frame, Entity entity) {
        Direction front = Direction.fromAxisAndDirection(frame.thin(), Direction.AxisDirection.POSITIVE);
        Vec3 middle = Vec3.atBottomCenterOf(frame.at(frame.width() / 2, 1));
        if (free(level, middle.add(front.getUnitVec3().scale(2))) < free(level, middle.add(front.getOpposite().getUnitVec3().scale(2)))) front = front.getOpposite();
        float wide = entity.getBbWidth();
        if (wide > 2.6F) for (Direction side : new Direction[]{front, front.getOpposite()}) {
            Vec3 at = middle.add(side.getUnitVec3().scale(wide / 2 + 1.5));
            if (level.noCollision(entity.getDimensions(entity.getPose()).makeBoundingBox(at).deflate(0.1))) return new Out(at, side);
        }
        // two who go through at the same time do not come out inside of each other, as long as the frame has room for both
        for (boolean alone : new boolean[]{true, false}) for (int k = 0; k < frame.width() / 2 - 1; k++) for (int side : new int[]{1, -1}) {
            Vec3 at = Vec3.atBottomCenterOf(frame.at(frame.width() / 2 + side * k, 1));
            AABB body = new AABB(at, at).inflate(0.35, 0, 0.35).expandTowards(0, 1.9, 0);
            if (level.noCollision(body) && (!alone || level.getEntitiesOfClass(LivingEntity.class, body, e -> e != entity && e.isAlive()).isEmpty())) return new Out(at, front);
        }
        return new Out(middle, front);
    }

    /** How much room there is around a point. */
    private static int free(ServerLevel level, Vec3 at) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at).offset(-2, 0, -2), BlockPos.containing(at).offset(2, 2, 2))) if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) n++;
        return n;
    }

    /** The beasts that go with a player: tame, awake, not told to stay, and not carrying somebody else. */
    private static List<Mob> pack(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(NEAR), m -> m.isAlive() && m instanceof OwnableEntity pet && pet.getOwner() == player && !m.isPassenger() && !m.isVehicle() && !m.isLeashed() && !m.isSleeping()
                && !(m instanceof TamableAnimal t && t.isOrderedToSit()) && !(m instanceof dragondeep.mob.LanternStag stag && stag.waits()) && !m.getType().toString().contains("companion"));
    }

    private static void follow(ServerLevel level, List<Mob> pack, Out to) {
        int i = 0;
        for (Mob mob : pack) {
            if (mob.isRemoved()) continue;
            Vec3 side = to.front.getClockWise().getUnitVec3().scale(((i & 1) == 0 ? 1 : -1) * (2.5 + i / 2 * 2.5)), at = to.at.add(side).add(to.front.getUnitVec3().scale(2 + mob.getBbWidth() * 0.6));
            for (int up = 0; up < 6 && !level.noCollision(mob.getDimensions(mob.getPose()).makeBoundingBox(at).deflate(0.05)); up++) at = at.add(0, 1, 0);
            mob.getNavigation().stop();
            mob.setPortalCooldown();
            mob.teleport(new TeleportTransition(level, at, Vec3.ZERO, to.front.toYRot(), 0, TeleportTransition.DO_NOTHING));
            i++;
        }
    }
}
