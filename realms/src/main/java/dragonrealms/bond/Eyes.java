package dragonrealms.bond;

import dragonrealms.build.Property;
import dragonrealms.roam.RoamNet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Sees things and points at them: ore that shows in a wall, a chest that nobody has opened, lava before the feet. Only what the eyes can really see from where they stand. */
public final class Eyes {
    private static final int WIDE = 13, HIGH = 7;

    /** What a player has already been shown, and until when nothing small is pointed at. */
    private static final class Shown {
        final LongOpenHashSet at = new LongOpenHashSet();
        final Map<String, Long> wondered = new HashMap<>();
        long quiet, danger;
        @Nullable
        BlockPos last;
        String kind = "";
        long since;
    }

    private static final Map<UUID, Shown> ALL = new HashMap<>();
    private final Companion who;
    private int looked;
    private BlockPos centre = BlockPos.ZERO;

    Eyes(Companion who) {
        this.who = who;
    }

    static void clear() {
        ALL.clear();
    }

    static void gone(ServerPlayer player) {
        ALL.remove(player.getUUID());
    }

    /** A mark in the world for one player. */
    static void ping(ServerPlayer to, int who, RoamNet.Sort sort, int entity, BlockPos at, int ticks) {
        PacketDistributor.sendToPlayer(to, new BondNet.Ping(who, sort.ordinal(), entity, at, ticks));
    }

    // ---- every tick

    void tick(ServerLevel level, ServerPlayer lead) {
        if (!BondConfig.PINGS.get() || !lead.isAlive() || lead.distanceToSqr(this.who) > 16 * 16 || this.who.battle.on() || this.who.chores.busy() || !this.who.awake()) return;
        if ((this.who.tickCount + this.who.slot * 5) % 4 == 0 && this.who.slot == 0) this.ahead(level, lead);
        int side = WIDE * 2 + 1, tall = HIGH * 2 + 1, all = side * side * tall;
        if (this.looked >= all) {
            // once around, and a pause
            if (this.who.tickCount % 40 != 0) return;
            this.looked = 0;
        }
        if (this.looked == 0) this.centre = this.who.blockPosition();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 96 && this.looked < all; n++, this.looked++) {
            p.set(this.centre.getX() + this.looked % side - WIDE, this.centre.getY() + this.looked / (side * side) - HIGH, this.centre.getZ() + this.looked / side % side - WIDE);
            if (!level.isLoaded(p)) continue;
            BlockState state = level.getBlockState(p);
            if (state.isAir()) continue;
            int worth = this.worth(level, p, state, lead);
            if (worth > 0 && this.show(level, lead, p.immutable(), state, worth)) return;
        }
    }

    private int worth(ServerLevel level, BlockPos at, BlockState state, ServerPlayer lead) {
        if (state.getBlock() instanceof SpawnerBlock) return 7;
        if (state.hasBlockEntity()) return level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity box && box.getLootTable() != null && !Property.owned(level, at) ? 8 : 0;
        if (!state.is(Tags.BlockItems.ORES.block())) return 0;
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (id.contains("debris")) return 12;
        if (id.contains("diamond")) return 11;
        if (id.contains("emerald")) return 9;
        if (id.contains("gold") || id.contains("sapphire") || id.contains("silver")) return 5;
        if (id.contains("coal")) return lead.getInventory().countItem(Items.COAL) + lead.getInventory().countItem(Items.TORCH) < 12 ? 3 : 0;
        return id.contains("copper") || id.contains("quartz") ? 1 : 4;
    }

    private boolean show(ServerLevel level, ServerPlayer lead, BlockPos at, BlockState state, int worth) {
        Shown s = ALL.computeIfAbsent(lead.getUUID(), _ -> new Shown());
        long now = level.getGameTime();
        if (s.quiet > now + 100000) s.quiet = 0;
        if (s.at.contains(at.asLong()) || s.quiet > now && worth < 8) return false;
        String kind = state.getBlock().getDescriptionId();
        // the rest of a vein is the same news
        if (s.last != null && kind.equals(s.kind) && s.last.closerThan(at, 7) && now - s.since < 6000) {
            s.at.add(at.asLong());
            return false;
        }
        // the player is looking at it already, or has dug it bare a moment ago
        Vec3 eye = lead.getEyePosition(), way = Vec3.atCenterOf(at).subtract(eye);
        if (way.length() < 3.4 || way.length() < 9 && way.normalize().dot(lead.getLookAngle()) > 0.9) return false;
        if (!this.sees(level, at)) return false;
        if (s.at.size() > 4000) s.at.clear();
        s.at.add(at.asLong());
        s.last = at;
        s.kind = kind;
        s.since = now;
        s.quiet = now + 500 + this.who.getRandom().nextInt(500);
        boolean chest = state.hasBlockEntity() && !(state.getBlock() instanceof SpawnerBlock), spawner = state.getBlock() instanceof SpawnerBlock;
        Shows.play(this.who, Shows.What.POINT, 0, null, Vec3.atCenterOf(at));
        ping(lead, this.who.getId(), spawner ? RoamNet.Sort.DANGER : chest ? RoamNet.Sort.CHEST : RoamNet.Sort.ORE, -1, at, 160);
        Component name = state.getBlock().getName();
        Quips.hush(lead, 1);
        String key = spawner ? "ping.spawner" : chest ? "ping.chest" : worth >= 9 ? "ping.treasure" : "ping.ore";
        Quips.write(this.who, lead, Quips.line(this.who, key, name));
        Quips.hush(lead, 120);
        // and offers to see to it
        if (!spawner && !chest && this.who.bond().order == Soul.Order.FOLLOW) Shows.after(34, () -> Ideas.offer(lead, this.who, at));
        return true;
    }

    private boolean sees(ServerLevel level, BlockPos at) {
        Vec3 eye = this.who.getEyePosition();
        for (Direction d : Direction.values()) {
            BlockPos side = at.relative(d);
            if (!level.getBlockState(side).getCollisionShape(level, side).isEmpty()) continue;
            Vec3 face = Vec3.atCenterOf(at).add(d.getStepX() * 0.52, d.getStepY() * 0.52, d.getStepZ() * 0.52);
            if (eye.subtract(face).dot(new Vec3(d.getStepX(), d.getStepY(), d.getStepZ())) <= 0) continue;
            if (level.clip(new ClipContext(eye, face, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this.who)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    // ---- "stop!"

    /** Lava or a deep hole a few steps before the one who walks there, perhaps without looking. */
    private void ahead(ServerLevel level, ServerPlayer lead) {
        if (this.who.stride.pace() < 0.1 || !lead.onGround() || lead.isCrouching() || lead.isPassenger() || lead.isCreative()) return;
        Shown s = ALL.computeIfAbsent(lead.getUUID(), _ -> new Shown());
        long now = level.getGameTime();
        if (s.danger > now && s.danger < now + 100000) return;
        Vec3 way = this.who.stride.heads();
        if (way.lengthSqr() < 0.004) return;
        way = way.normalize();
        for (int k = 1; k <= 3 + this.who.stride.pace() * 11; k++) {
            BlockPos at = BlockPos.containing(lead.position().add(way.scale(k)).add(0, 0.3, 0));
            if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return;
            int deep = 0;
            BlockPos.MutableBlockPos p = at.mutable();
            while (deep < 12 && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty()) {
                p.move(0, -1, 0);
                deep++;
            }
            boolean lava = level.getFluidState(p).is(FluidTags.LAVA);
            if (!lava && (deep < 9 || !level.getFluidState(p).isEmpty())) continue;
            s.danger = now + 900;
            ping(lead, this.who.getId(), RoamNet.Sort.DANGER, -1, lava ? p.immutable() : at, 70);
            Component line = Quips.line(this.who, lava ? "ping.lava" : "ping.hole");
            dragonrealms.people.Said.tell(this.who, line);
            lead.sendOverlayMessage(Component.empty().append(this.who.bond().title()).append(": ").append(line).withColor(0xFFB070));
            Quips.hush(lead, 60);
            dragonrealms.people.Folks.shout(this.who);
            return;
        }
    }

    // ---- what a player looks at for a while

    static void wonder(ServerPlayer p, @Nullable BlockPos at, @Nullable Entity entity) {
        String key;
        Component name;
        if (entity instanceof Animal a) {
            key = a instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerReference() != null ? "wonder.pet" : "wonder.animal";
            name = a.getDisplayName();
        } else if (at != null && entity == null) {
            BlockState state = p.level().getBlockState(at);
            String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            key = id.contains("nether_portal") ? "wonder.portal" : id.contains("enchanting") ? "wonder.enchant" : id.endsWith("_bed") ? "wonder.bed" : id.contains("bookshelf") ? "wonder.books" : id.contains("beehive") || id.contains("bee_nest") ? "wonder.bees" : id.contains("jukebox") ? "wonder.music"
                    : id.contains("dragon") && id.contains("egg") ? "wonder.egg" : id.contains("lava") ? "wonder.lava" : id.contains("anvil") ? "wonder.anvil" : id.contains("crying") ? "wonder.crying" : id.contains("campfire") ? "wonder.fire" : id.endsWith("sign") ? "wonder.sign" : null;
            name = state.getBlock().getName();
        } else return;
        if (key == null) return;
        Shown s = ALL.computeIfAbsent(p.getUUID(), _ -> new Shown());
        long now = p.level().getGameTime(), until = s.wondered.getOrDefault(key, 0L);
        if (until > now && until < now + 100000) return;
        for (Companion c : Band.near(p, 12)) if (Shows.free(c) && Quips.say(c, p, key, 4000, name)) {
            s.wondered.put(key, now + 6000);
            return;
        }
    }
}
