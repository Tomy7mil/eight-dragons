package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Folks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Those who live around the hearth of a player: they are there whenever somebody comes near, and nowhere else. */
final class House {
    private static final int COME = 72, GO = 128;

    private House() {
    }

    /** Where somebody of the family has their home, or null. */
    @Nullable
    static GlobalPos of(MinecraftServer server, Soul soul) {
        // what the player has given them counts before the fire of the family
        if (soul.house != null) return soul.house;
        Bonds bonds = Bonds.of(server);
        GlobalPos at = soul.owner == null ? null : bonds.hearth(soul.owner);
        if (at == null && soul.birth != null) for (UUID parent : soul.birth.parents) if (at == null) at = bonds.hearth(parent);
        return at;
    }

    /** Whether somebody is where they live and does what one does at home: also those of the band who have been sent there. */
    static boolean lives(MinecraftServer server, Soul soul) {
        return soul.life == Soul.Life.HOME || soul.order == Soul.Order.WAIT && soul.post != null && soul.post.equals(of(server, soul));
    }

    // ---- a home of one's own

    /** The bed that is pointed at, or the place, becomes the home of somebody; for several of them the beds around it are shared out. @param stays whether they go and live there now */
    static void assign(ServerPlayer player, List<Soul> who, BlockPos at, boolean stays) {
        ServerLevel level = player.level();
        List<Soul> all = who.stream().filter(s -> s.outing.isEmpty() && s.owner != null).toList();
        if (all.isEmpty()) return;
        Companion first = all.stream().map(s -> s.body).filter(b -> b instanceof Companion c && !c.isRemoved() && c.level() == level).map(b -> (Companion) b).findFirst().orElse(null);
        if ("others".equals(Rock.whose(level, all.getFirst(), at))) {
            if (first != null) dragonrealms.people.Said.tell(first, dragonrealms.people.Said.pick("bond.dragon_realms.house.others", first.getRandom()));
            player.sendOverlayMessage(Band.text("house.others.why").withColor(0xE8B898));
            return;
        }
        List<BlockPos> beds = new java.util.ArrayList<>();
        BlockPos pointed = head(level, at);
        if (pointed != null) beds.add(pointed);
        if (pointed != null && all.size() > 1) {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-9, -4, -9), at.offset(9, 4, 9))) if (p.equals(head(level, p)) && !p.equals(pointed) && dweller(player, p, all) == null) beds.add(p.immutable());
            beds.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(pointed)));
        }
        Soul other = pointed == null ? null : dweller(player, pointed, all);
        if (other != null) {
            if (all.size() == 1) {
                player.sendOverlayMessage(Band.text("house.taken", other.shortName()).withColor(0xE8B898));
                return;
            }
            beds.remove(pointed);
        }
        BlockPos spot = level.getBlockState(at).getCollisionShape(level, at).isEmpty() ? at : at.above();
        if (!Ground.stands(level, spot)) spot = player.blockPosition();
        int slept = 0;
        // whoever has one of these beds already keeps it
        java.util.Map<Soul, BlockPos> own = new java.util.HashMap<>();
        if (all.size() > 1) for (Soul soul : all) if (soul.house != null && soul.house.dimension().equals(level.dimension()) && beds.remove(soul.house.pos())) own.put(soul, soul.house.pos());
        for (Soul soul : all) {
            BlockPos bed = own.containsKey(soul) ? own.get(soul) : beds.isEmpty() ? null : beds.removeFirst();
            soul.house = GlobalPos.of(level.dimension(), bed != null ? bed : spot.immutable());
            if (bed != null) slept++;
            if (stays) settle(player, soul);
        }
        Bonds.of(player).sort();
        if (first != null) dragonrealms.people.Said.tell(first, dragonrealms.people.Said.pick("bond.dragon_realms.yes.house" + (stays ? "" : ".note"), first.getRandom()));
        Orders.heard(player, all, Orders.HOUSE, null, pointed != null ? pointed : spot);
        // after the line that says who has understood
        var short_ = all.size() == 1 ? Band.text("house.nobed", all.getFirst().shortName()) : Band.text("house.beds", slept, all.size());
        if (slept < all.size()) Shows.after(50, () -> player.sendOverlayMessage(short_.withColor(0xE8D8A8)));
    }

    /** The head of a bed, wherever one points at it, or null. */
    @Nullable
    private static BlockPos head(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (!(state.getBlock() instanceof BedBlock)) return null;
        return state.getValue(BedBlock.PART) == BedPart.HEAD ? at.immutable() : at.relative(state.getValue(BedBlock.FACING)).immutable();
    }

    /** Whose bed it is, if it is not one of these. */
    @Nullable
    private static Soul dweller(ServerPlayer player, BlockPos bed, List<Soul> but) {
        GlobalPos at = GlobalPos.of(player.level().dimension(), bed);
        for (Soul s : Bonds.of(player).souls()) if (at.equals(s.house) && !but.contains(s) && s.life != Soul.Life.DEAD) return s;
        return null;
    }

    /** Out of the band, and on their way to where they live now. */
    static void settle(ServerPlayer player, Soul soul) {
        soul.life = Soul.Life.HOME;
        soul.order = Soul.Order.FOLLOW;
        soul.post = null;
        // who works for a wage is paid for the days on the road
        soul.until = 0;
        soul.due = 0;
        Bonds.of(player).sort();
        if (!(soul.body instanceof Companion body) || body.isRemoved()) return;
        body.chores.stop();
        body.battle.stop();
        body.wits.drop();
        if (body.isSleeping()) body.stopSleeping();
        soul.leaves = 240;
    }

    /** ticks that it takes to get there on foot */
    private static long road(ServerLevel from, Vec3 at, GlobalPos home) {
        if (!home.dimension().equals(from.dimension())) return 3000;
        return (long) Math.clamp(Math.sqrt(home.pos().distToCenterSqr(at)) / Stride.WALK, 60, 9000);
    }

    /** One tick of whoever has just said goodbye and lives too far away to be seen arriving. @return whether they are on their way */
    private static boolean leaves(ServerLevel level, Companion who, GlobalPos home) {
        Soul soul = who.bond();
        boolean near = home.dimension().equals(level.dimension()) && home.pos().closerToCenterThan(who.position(), 60);
        if (soul.leaves <= 0 || near) {
            soul.leaves = 0;
            return false;
        }
        soul.leaves--;
        Vec3 way = near || !home.dimension().equals(level.dimension()) ? Vec3.directionFromRotation(0, who.getYRot()) : Vec3.atCenterOf(home.pos()).subtract(who.position()).horizontal().normalize();
        if (who.stride.idle() && soul.leaves % 20 == 0) {
            for (int i = 0; i < 6; i++) {
                Vec3 to = Ground.floor(level, who.position().add(way.yRot(i % 2 == 0 ? i * 0.3F : -i * 0.3F).scale(11)), 5);
                if (to == null) continue;
                who.stride.go(to, Stride.WALK * 1.1, 1);
                break;
            }
        }
        boolean gone = soul.leaves < 190 && Folks.unseen(level, who.position());
        if (!gone && soul.leaves > 0) return true;
        soul.leaves = 0;
        soul.due = level.getGameTime() + road(level, who.position(), home);
        soul.at = home;
        if (!gone) level.sendParticles(ParticleTypes.POOF, who.getX(), who.getY(0.5), who.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
        who.discard();
        return true;
    }

    /** Once a second for all of them. */
    static void tick(MinecraftServer server) {
        Bonds bonds = Bonds.of(server);
        for (Soul soul : List.copyOf(bonds.souls())) {
            if (soul.life != Soul.Life.HOME) continue;
            GlobalPos home = of(server, soul);
            boolean out = soul.body != null && !soul.body.entity().isRemoved();
            if (home == null) continue;
            ServerLevel level = server.getLevel(home.dimension());
            if (level == null) continue;
            double near = Double.MAX_VALUE;
            for (ServerPlayer p : level.players()) if (!p.isSpectator()) near = Math.min(near, p.position().distanceToSqr(Vec3.atCenterOf(home.pos())));
            if (out) {
                var body = soul.body.entity();
                if (soul.leaves > 0) continue;
                if (body.level() != level || near > GO * GO && level.getNearestPlayer(body, 64) == null) body.discard();
                continue;
            }
            if (soul.birth != null && soul.birth.nest != null) continue;
            if (near > COME * COME || !level.isLoaded(home.pos())) continue;
            if (soul.hurt > level.getGameTime() || soul.due > level.getGameTime()) continue;
            soul.hurt = soul.due = 0;
            appear(level, soul, home.pos());
        }
    }

    private static void appear(ServerLevel level, Soul soul, BlockPos home) {
        if (soul.birth != null && !soul.birth.grown()) {
            Nursery.appear(level, soul, home);
            return;
        }
        List<BlockPos> floor = Ground.around(level, home.relative(net.minecraft.core.Direction.UP, 0), 7, 60);
        if (floor.isEmpty()) for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (floor.isEmpty()) floor = Ground.around(level, home.relative(d), 7, 60);
        if (floor.isEmpty()) return;
        if (soul.house != null) floor = floor.stream().filter(p -> p.closerThan(home, 6)).toList().isEmpty() ? floor : floor.stream().filter(p -> p.closerThan(home, 6)).toList();
        BlockPos at = floor.get(level.getRandom().nextInt(floor.size()));
        Band.body(level, soul, Vec3.atBottomCenterOf(at), level.getRandom().nextFloat() * 360);
    }

    /** Beds around the hearth that nobody lies in, the closest first. */
    @Nullable
    static BlockPos bed(ServerLevel level, BlockPos home, Vec3 from, int range, @Nullable Soul who) {
        BlockPos best = null;
        java.util.Set<GlobalPos> taken = new java.util.HashSet<>();
        for (Soul s : Bonds.of(level.getServer()).souls()) if (s != who && s.house != null) taken.add(s.house);
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-range, -5, -range), home.offset(range, 7, range))) {
            if (!level.isLoaded(p)) continue;
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD || state.getValue(BedBlock.OCCUPIED) || taken.contains(GlobalPos.of(level.dimension(), p))) continue;
            if (best == null || p.distToCenterSqr(from) < best.distToCenterSqr(from)) best = p.immutable();
        }
        return best;
    }

    /** Moves in, or out into the world with the player. */
    static void stay(ServerPlayer player, Soul soul) {
        soul.life = Soul.Life.HOME;
        soul.order = Soul.Order.FOLLOW;
        soul.post = null;
        soul.outing = "";
        Bonds.of(player).sort();
        if (soul.body instanceof Companion body) {
            GlobalPos home = of(player.level().getServer(), soul);
            boolean here = home != null && home.dimension().equals(body.level().dimension()) && home.pos().closerToCenterThan(body.position(), 48);
            body.chores.stop();
            body.battle.stop();
            if (!here) {
                ((ServerLevel) body.level()).sendParticles(ParticleTypes.POOF, body.getX(), body.getY(0.5), body.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
                body.discard();
            }
        }
    }

    static boolean go(ServerPlayer player, Soul soul) {
        if (!Band.room(player)) return false;
        soul.life = Soul.Life.BAND;
        soul.owner = player.getUUID();
        soul.order = Soul.Order.FOLLOW;
        soul.stance = Soul.Stance.BOLD;
        soul.due = soul.leaves = 0;
        if (soul.wage > 0) soul.until = player.level().getGameTime() + 24000;
        Bonds.of(player).sort();
        if (soul.body instanceof Companion body) body.embody(soul);
        return true;
    }

    /** What the fire knows: who lives here and how they are. */
    static void tell(ServerPlayer player) {
        List<Soul> all = Bonds.of(player).household(player.getUUID());
        if (all.isEmpty()) {
            Band.tell(player, Words.text("home.empty"));
            return;
        }
        var line = Words.text("home.here");
        for (int i = 0; i < all.size(); i++) line.append(i == 0 ? " " : ", ").append(all.get(i).title());
        Band.tell(player, line);
    }

    // ---- a day at home

    /** What somebody who lives there does now, chosen anew from time to time. */
    static final class Day {
        private final Companion who;
        private int until, checks, lost, days = -1;
        @Nullable
        private Vec3 at, look;
        private Act act = Act.IDLE;
        private long greeted = -100000, cooked = -1;
        @Nullable
        private BlockPos bed;

        Day(Companion who) {
            this.who = who;
        }

        void tick(ServerLevel level) {
            GlobalPos home = of(level.getServer(), this.who.bond());
            if (home == null || !home.dimension().equals(level.dimension())) return;
            int t = this.who.tickCount, hour = Folks.hour(level);
            if (leaves(level, this.who, home)) return;
            Vec3 door = Vec3.atBottomCenterOf(home.pos());
            if (door.distanceToSqr(this.who.position()) > 30 * 30) {
                this.who.act(Act.IDLE);
                this.who.stride.go(door, Stride.WALK, 2);
                if (this.who.stride.idle() && t % 60 == 0 && ++this.lost > 4 && Folks.unseen(level, this.who.position()) && Folks.unseen(level, door)) this.who.discard();
                return;
            }
            this.lost = 0;
            // somebody comes home
            if (t % 20 == 0) this.greet(level, home.pos());
            boolean night = hour > 13200 && hour < 23200;
            if (night) {
                if (this.bed == null && --this.checks < 0) {
                    this.checks = 60;
                    // one's own bed; if that is gone, any other that is nobody's
                    BlockPos own = this.who.bond().house == null ? null : head(level, home.pos());
                    this.bed = own != null && !level.getBlockState(own).getValue(BedBlock.OCCUPIED) ? own : bed(level, home.pos(), this.who.position(), 14, this.who.bond());
                }
                if (this.bed != null) {
                    if (this.bed.distToCenterSqr(this.who.position()) > 5) {
                        this.who.act(Act.IDLE);
                        this.who.stride.go(Vec3.atBottomCenterOf(this.bed), Stride.WALK * 0.8, 1);
                        if (this.who.stride.idle() && ++this.checks > 200) this.who.setPos(Vec3.atBottomCenterOf(this.bed).add(0, 0.6, 0));
                        return;
                    }
                    this.who.stride.stop();
                    if (!this.who.startSleeping(this.bed)) this.bed = null;
                    return;
                }
            } else this.bed = null;
            if (t > this.until) this.choose(level, home.pos(), hour);
            if (this.at != null && this.at.distanceToSqr(this.who.position()) > 1.3) {
                this.who.act(Act.IDLE);
                this.who.stride.go(this.at, Stride.WALK * 0.75, 0);
                if (this.who.stride.idle() && t % 40 == 0) this.until = Math.min(this.until, t + 40);
                return;
            }
            if (!this.who.stride.idle()) this.who.stride.stop();
            if (this.look != null) this.who.turn(this.look, 10);
            if (this.store != null && this.store.closerToCenterThan(this.who.position(), 3.5)) {
                this.who.chores.store(level, this.store);
                this.store = null;
                this.until = Math.min(this.until, t + 50);
            }
            this.who.act(this.act);
        }

        private void choose(ServerLevel level, BlockPos home, int hour) {
            var dice = this.who.getRandom();
            this.until = this.who.tickCount + 260 + dice.nextInt(500);
            this.at = null;
            this.look = null;
            this.act = Act.IDLE;
            List<BlockPos> floor = Ground.around(level, this.who.blockPosition(), 9, 140);
            if (floor.isEmpty()) return;
            // wood for the fire, a broom, something on the stove, a book, a look out of the window, the children
            Child child = level.getNearestEntity(Child.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().range(14).ignoreLineOfSight(), this.who, this.who.getX(), this.who.getY(), this.who.getZ(), this.who.getBoundingBox().inflate(14));
            int what = dice.nextInt(child == null ? 6 : 8);
            Vec3 fire = Vec3.atCenterOf(home);
            if (this.who.bond().house != null && this.useful(level, home)) return;
            switch (what) {
                case 0, 1 -> {
                    this.at = beside(floor, home, dice.nextInt(3));
                    this.look = fire;
                    this.act = what == 0 ? Act.STIR : Act.CROUCH;
                }
                case 2 -> {
                    this.at = Vec3.atBottomCenterOf(floor.get(dice.nextInt(floor.size())));
                    this.act = Act.SWEEP;
                }
                case 3 -> {
                    this.at = Vec3.atBottomCenterOf(floor.get(dice.nextInt(floor.size())));
                    this.act = Act.READ;
                }
                case 6, 7 -> {
                    this.at = Ground.floor(level, child.position().add(1.1, 0, 0.4), 1);
                    this.look = child.position();
                    this.act = child.guise().age() == dragonrealms.people.Age.BABY ? Act.ROCK : Act.TALK;
                }
                default -> {
                    this.at = Vec3.atBottomCenterOf(floor.get(dice.nextInt(floor.size())));
                    this.act = dice.nextInt(3) == 0 ? Act.LEAN : Act.IDLE;
                }
            }
            if (this.at != null && Vec3.atCenterOf(home).distanceToSqr(this.at) > Hearths.WIDE * Hearths.WIDE) this.at = Vec3.atBottomCenterOf(home).add(1, 0, 1);
        }

        /** By day somebody with a house of their own looks after it: what is ripe, the chest, the animals, and a round to see that all is well. */
        private boolean useful(ServerLevel level, BlockPos home) {
            var dice = this.who.getRandom();
            int day = (int) (level.getGameTime() / 12000);
            if (this.days != day && Chores.ripe(level, home) && !this.who.chores.full()) {
                this.days = day;
                this.who.chores.begin(Chores.Task.CROPS, home);
                return true;
            }
            if (dice.nextInt(3) == 0) {
                BlockPos chest = this.who.chores.laden() ? Chores.chest(level, home) : null;
                Vec3 at = chest == null ? null : Ground.around(level, chest, 2, 20).stream().filter(p -> p.distManhattan(chest) <= 2).findFirst().map(Vec3::atBottomCenterOf).orElse(null);
                if (at != null) {
                    this.at = at;
                    this.look = Vec3.atCenterOf(chest);
                    this.act = Act.IDLE;
                    this.until = this.who.tickCount + 300;
                    this.store = chest;
                    return true;
                }
            }
            if (dice.nextInt(3) > 0) return false;
            for (int i = 0; i < 6; i++) {
                double a = dice.nextDouble() * Math.PI * 2, r = 5 + dice.nextInt(9);
                Vec3 at = Ground.floor(level, Vec3.atBottomCenterOf(home).add(Math.cos(a) * r, 0, Math.sin(a) * r), 5);
                if (at == null) continue;
                this.at = at;
                this.look = at.add(Math.cos(a) * 8, 1.5, Math.sin(a) * 8);
                this.act = Act.LOOK;
                this.until = this.who.tickCount + 200 + dice.nextInt(120);
                return true;
            }
            return false;
        }

        @Nullable
        private BlockPos store;

        @Nullable
        private static Vec3 beside(List<BlockPos> floor, BlockPos home, int skip) {
            return floor.stream().filter(p -> p.distManhattan(home) <= 3 && !p.equals(home)).sorted(java.util.Comparator.comparingInt(p -> p.distManhattan(home))).skip(skip).findFirst().map(Vec3::atBottomCenterOf).orElse(null);
        }

        private void greet(ServerLevel level, BlockPos home) {
            for (ServerPlayer player : level.players()) {
                if (!Band.commands(player, this.who.bond()) || player.distanceToSqr(this.who) > 100 || !home.closerToCenterThan(player.position(), 20) || !this.who.hasLineOfSight(player)) continue;
                boolean away = level.getGameTime() - this.greeted > 6000;
                this.greeted = level.getGameTime();
                if (!away) return;
                if (this.who.bond().house != null && bed(level, home, this.who.position(), 14, this.who.bond()) == null && head(level, home) == null) {
                    dragonrealms.people.Said.tell(this.who, dragonrealms.people.Said.pick("bond.dragon_realms.house.bedless", this.who.getRandom()));
                    return;
                }
                Tie tie = Bonds.of(player).tie(player.getUUID(), this.who.bond().id);
                boolean dear = tie.married();
                if (dear && tie.quarrel <= Friendship.day(player)) this.who.wits.gesture(this.who.getRandom().nextBoolean() ? Act.HUG : Act.KISS_CHEEK, 50, player);
                dragonrealms.people.Said.tell(this.who, dragonrealms.people.Said.pick("bond.dragon_realms.home." + (dear ? "love" : "family"), this.who.getRandom()));
                // something warm, once a day
                int day = Friendship.day(player);
                if (this.cooked != day && dear) {
                    this.cooked = day;
                    Folks.give(player, dragonheroes.Growth.thing(new String[]{"rabbit_stew", "pumpkin_pie*2", "cooked_beef*3", "cookie*8", "mushroom_stew", "baked_potato*4"}[this.who.getRandom().nextInt(6)]));
                }
                return;
            }
        }
    }
}
