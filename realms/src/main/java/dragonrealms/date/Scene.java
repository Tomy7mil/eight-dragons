package dragonrealms.date;

import dragonrealms.people.Act;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Something that happens between players and people for some minutes. However it ends, everything is as it was before: {@link #clean} sees to that, and may be called at any time. */
abstract class Scene {
    private static int count;

    final int id = ++count;
    final ServerLevel level;
    final List<ServerPlayer> players = new ArrayList<>();
    final List<Actor> actors = new ArrayList<>();
    final Props props;
    private final Map<UUID, Entity> seats = new HashMap<>();
    private final Map<UUID, Vec3> back = new HashMap<>();
    private final Map<UUID, Float> health = new HashMap<>();
    /** what stands on the table and would be before a face: those who sit there do not see it for so long. Nothing happens to it. */
    private final Map<UUID, List<BlockPos>> hidden = new HashMap<>();
    boolean over;
    int t;

    Scene(ServerLevel level, ServerPlayer player) {
        this.level = level;
        this.players.add(player);
        this.props = new Props(level);
    }

    ServerPlayer host() {
        return this.players.getFirst();
    }

    boolean has(ServerPlayer player) {
        return this.players.contains(player);
    }

    /** Every tick, while all are well. */
    abstract void play();

    /** Something has come between: a blow, a long way, somebody who is gone. @param who the player because of whom, or null */
    abstract void broken(@Nullable ServerPlayer who);

    void choose(ServerPlayer player, int answer) {
    }

    void stepped(ServerPlayer player, int grade) {
    }

    /** Whether nobody may go far away from it. */
    boolean binds() {
        return true;
    }

    final void tick() {
        if (this.over) return;
        this.t++;
        for (ServerPlayer p : List.copyOf(this.players)) {
            Float before = this.health.put(p.getUUID(), p.getHealth());
            boolean hurt = this.binds() && before != null && p.getHealth() < before - 0.4F && p.hurtTime > 0;
            if (!p.isAlive() || p.hasDisconnected() || p.isRemoved() || p.level() != this.level || p.isSpectator() || hurt) {
                this.broken(p);
                if (this.over) return;
            }
        }
        for (Actor a : this.actors) if (a.gone() || a.body.hurtTime > 5) {
            this.broken(null);
            if (this.over) return;
        }
        this.play();
    }

    /** Sits a player down, or puts them on their mark for a dance. */
    @Nullable
    Entity seat(ServerPlayer player, Vec3 feet, Vec3 out) {
        this.back.put(player.getUUID(), out);
        player.stopRiding();
        Entity mount = this.props.mount(feet);
        if (!player.startRiding(mount, true, false)) {
            this.props.remove(mount);
            return null;
        }
        this.seats.put(player.getUUID(), mount);
        return mount;
    }

    /** Flowers and cakes out of the picture, for this player only. */
    void bare(ServerPlayer player, List<BlockPos> tables) {
        Set<BlockPos> all = new LinkedHashSet<>();
        for (BlockPos table : tables) {
            BlockPos on = table.above();
            BlockState state = this.level.getBlockState(on);
            if (!state.isAir() && !state.hasBlockEntity() && state.getLightEmission(this.level, on) == 0 && !state.isCollisionShapeFullBlock(this.level, on) && !tables.contains(on)) all.add(on.immutable());
            for (Direction d : Direction.Plane.HORIZONTAL) if (this.level.getBlockState(on.relative(d)).getBlock() instanceof FlowerPotBlock || this.level.getBlockState(on.relative(d)).getBlock() instanceof CakeBlock) all.add(on.relative(d).immutable());
        }
        for (BlockPos pos : all) player.connection.send(new ClientboundBlockUpdatePacket(pos, Blocks.AIR.defaultBlockState()));
        this.hidden.put(player.getUUID(), List.copyOf(all));
    }

    boolean seated(ServerPlayer player) {
        Entity e = this.seats.get(player.getUUID());
        return e != null && player.getVehicle() == e;
    }

    /** Up again, on firm ground. */
    void rise(ServerPlayer player) {
        List<BlockPos> bare = this.hidden.remove(player.getUUID());
        if (bare != null && !player.hasDisconnected() && player.level() == this.level) for (BlockPos pos : bare) if (this.level.isLoaded(pos)) player.connection.send(new ClientboundBlockUpdatePacket(this.level, pos));
        Entity mount = this.seats.remove(player.getUUID());
        Vec3 out = this.back.remove(player.getUUID());
        DateNet.still(player);
        if (mount == null) return;
        boolean sat = player.getVehicle() == mount;
        if (sat) player.stopRiding();
        this.props.remove(mount);
        if (!sat || out == null || player.isRemoved() || player.level() != this.level) return;
        Vec3 floor = dragonrealms.bond.Ground.floor(this.level, out, 2);
        if (floor == null) floor = out;
        player.teleportTo(floor.x, floor.y, floor.z);
        player.resetFallDistance();
    }

    void leave(ServerPlayer player) {
        this.rise(player);
        this.players.remove(player);
        DateNet.send(player, new DateNet.Over());
    }

    void clean() {
        this.over = true;
        for (ServerPlayer p : List.copyOf(this.players)) {
            this.rise(p);
            DateNet.send(p, new DateNet.Over());
        }
        for (Actor a : this.actors) a.release();
        this.props.clean();
    }

    void pose(ServerPlayer player, Act act, int ticks) {
        DateNet.pose(player, act, ticks);
    }
}
