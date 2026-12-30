package dragonrealms.bond;

import dragonrealms.people.Folks;
import dragonrealms.people.Trait;
import dragonrealms.realm.Realms;
import dragonrealms.roam.Parties;
import dragonrealms.roam.RoamNet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What people come up with: they propose something, and the player nods, shakes the head or says so. A race to that tree, a fire for the night, some wood while we are here. */
public final class Ideas {
    /** whoever has an evening with somebody in the next five minutes keeps their mind on it */
    private static final int SOON = 6000;

    /** Somebody waits for a yes or a no. */
    private record Asked(Companion who, Component line, long since, long until, Runnable yes, @Nullable Runnable no) {
    }

    /** Two run to a flag. */
    private static final class Race {
        final ServerPlayer player;
        final Companion who;
        final BlockPos goal;
        final double fast;
        int t = -70;

        Race(ServerPlayer player, Companion who, BlockPos goal, double fast) {
            this.player = player;
            this.who = who;
            this.goal = goal;
            this.fast = fast;
        }
    }

    /** A fire that one of them has lit, and what stood there before. */
    private record Fire(ServerLevel level, BlockPos at, UUID player) {
    }

    private static final Map<UUID, Asked> ASKED = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final Map<UUID, String> LAST = new HashMap<>();
    private static final List<Race> RACES = new ArrayList<>();
    private static final List<Fire> FIRES = new ArrayList<>();

    private Ideas() {
    }

    static void clear() {
        ASKED.clear();
        NEXT.clear();
        LAST.clear();
        RACES.clear();
        FIRES.clear();
    }

    static void gone(ServerPlayer p) {
        ASKED.remove(p.getUUID());
        RACES.removeIf(r -> r.player == p);
        for (Fire f : List.copyOf(FIRES)) if (f.player.equals(p.getUUID())) out(f);
    }

    /** Something else is asked of them now. */
    static void drop(Companion c) {
        RACES.removeIf(r -> r.who == c);
        ASKED.values().removeIf(a -> a.who == c);
    }

    /** Before the world is put away: no fire of theirs stays in it. */
    static void stopping() {
        for (Fire f : List.copyOf(FIRES)) out(f);
    }

    // ---- to ask

    static boolean asked(ServerPlayer p) {
        Asked a = ASKED.get(p.getUUID());
        return a != null && a.until > p.level().getGameTime();
    }

    static boolean ask(ServerPlayer p, Companion c, String key, int ticks, Runnable yes, @Nullable Runnable no, Object... with) {
        if (asked(p) || !Shows.free(c) || !Quips.has(key) || dragonrealms.date.Dates.soon(p, c.bond().id, SOON)) return false;
        Component line = Quips.line(c, key, with);
        long now = p.level().getGameTime();
        ASKED.put(p.getUUID(), new Asked(c, line, now, now + ticks, yes, no));
        // over the head, and in the chat for whoever is looking somewhere else
        Quips.write(c, p, line);
        Quips.hush(p, 140);
        c.wits.stare(p, 80);
        dragonheroes.Chimes.tell(p, dragonheroes.Chimes.PAGE);
        remind(p, ASKED.get(p.getUUID()), now);
        return true;
    }

    /** The question and how to answer it, in turns. */
    private static void remind(ServerPlayer p, Asked a, long now) {
        Companion c = a.who;
        if ((now - a.since) / 50 % 2 == 0) p.sendOverlayMessage(Component.empty().append(c.bond().title()).append(": ").append(a.line).withColor(0xF4ECD8));
        else p.sendOverlayMessage(Component.empty().append(c.bond().title()).append(" · ").append(Component.translatable(Quips.KEY + "ask.how")).withColor(0xE8D8A8));
    }

    /** The head has said it: only if it was meant for the one who asks. */
    static boolean answer(ServerPlayer p, boolean yes) {
        Asked a = ASKED.get(p.getUUID());
        if (a == null || a.who.isRemoved()) return false;
        Vec3 way = a.who.getEyePosition().subtract(p.getEyePosition());
        if (way.length() > 12 || way.normalize().dot(p.getLookAngle()) < 0.2 || p.getKnownMovement().horizontalDistanceSqr() > 0.01) return false;
        return reply(p, yes);
    }

    /** @return whether there was a question at all */
    static boolean reply(ServerPlayer p, boolean yes) {
        Asked a = ASKED.remove(p.getUUID());
        if (a == null || a.until < p.level().getGameTime() || a.who.isRemoved()) return false;
        p.sendOverlayMessage(Component.translatable(Quips.KEY + (yes ? "ask.yes" : "ask.no")).withColor(yes ? 0xA8E8A0 : 0xE8B898));
        if (yes) {
            Shows.play(a.who, Shows.What.NOD, 4, p, null);
            a.yes.run();
        } else if (a.no != null) a.no.run();
        else Quips.tell(a.who, "no.ok");
        return true;
    }

    /** "I could get that out of the wall." */
    static void offer(ServerPlayer p, Companion c, BlockPos at) {
        if (c.isRemoved() || c.bond() == null || c.battle.on() || c.chores.busy() || c.distanceToSqr(p) > 400 || asked(p) || !c.level().isLoaded(at)) return;
        if (c.level().getBlockState(at).isAir() || c.stride.pace() > 0.2 || !c.chores.picks()) return;
        ask(p, c, "idea.dig", 260, () -> dig(p, c, at), null);
    }

    private static void dig(ServerPlayer p, Companion c, BlockPos at) {
        if (!c.isAlive() || c.bond() == null || c.battle.on()) return;
        var before = count(c);
        c.chores.begin(Chores.Task.DIG, at);
        Shows.after(40, () -> wait(p, c, before, 40));
    }

    private static Map<net.minecraft.world.item.Item, Integer> count(Companion c) {
        Map<net.minecraft.world.item.Item, Integer> all = new HashMap<>();
        for (int i = 0; i < c.bond().pack.getContainerSize(); i++) if (!c.bond().pack.getItem(i).isEmpty()) all.merge(c.bond().pack.getItem(i).getItem(), c.bond().pack.getItem(i).getCount(), Integer::sum);
        return all;
    }

    /** Until the work is done, and then it flies over. */
    private static void wait(ServerPlayer p, Companion c, Map<net.minecraft.world.item.Item, Integer> before, int left) {
        if (c.isRemoved() || c.bond() == null || p.hasDisconnected() || left <= 0) return;
        if (c.chores.busy() || c.battle.on() || c.distanceToSqr(p) > 49 && left > 6) {
            Shows.after(20, () -> wait(p, c, before, left - 1));
            return;
        }
        int thrown = 0;
        for (int i = 0; i < c.bond().pack.getContainerSize() && thrown < 3; i++) {
            var stack = c.bond().pack.getItem(i);
            int more = stack.isEmpty() ? 0 : count(c).getOrDefault(stack.getItem(), 0) - before.getOrDefault(stack.getItem(), 0);
            if (more <= 0) continue;
            Care.toss(c, p, stack.split(Math.min(more, stack.getCount())), thrown++ == 0 ? "give.dug" : "");
        }
    }

    // ---- to come up with something

    static void tick(ServerPlayer p) {
        long now = p.level().getGameTime();
        Asked a = ASKED.get(p.getUUID());
        if (a != null) {
            if (a.until > now + 100000 || a.who.isRemoved()) ASKED.remove(p.getUUID());
            else if (a.until <= now) {
                ASKED.remove(p.getUUID());
                if (Shows.free(a.who)) Quips.say(a.who, p, "ask.late", 1200);
            } else remind(p, a, now);
            return;
        }
        long next = NEXT.computeIfAbsent(p.getUUID(), _ -> now + 2400);
        if (next > now && next < now + 100000 || !BondConfig.CHATTER.get() || !p.isAlive() || p.isSpectator() || Parties.out(p)) return;
        List<Companion> mates = Band.near(p, 9).stream().filter(c -> Shows.free(c) && !c.chores.busy() && c.bond().order == Soul.Order.FOLLOW && c.bond().outing.isEmpty()).toList();
        if (mates.isEmpty() || p.getHealth() < p.getMaxHealth() * 0.4F || p.isInWater() || p.isPassenger() || p.isSleeping()) {
            NEXT.put(p.getUUID(), now + 200);
            return;
        }
        Companion c = mates.get(p.getRandom().nextInt(mates.size()));
        if (dragonrealms.date.Dates.soon(p, c.bond().id, SOON)) {
            NEXT.put(p.getUUID(), now + 1200);
            return;
        }
        NEXT.put(p.getUUID(), now + (propose(p, c, now) ? 5200 + p.getRandom().nextInt(4000) : 500));
    }

    /** Whatever the moment asks for. */
    static boolean propose(ServerPlayer p, Companion c, long now) {
        ServerLevel level = p.level();
        String last = LAST.getOrDefault(p.getUUID(), "");
        int hour = Folks.hour(level);
        boolean home = Realms.of(level).at(p.position()) != null, over = level.dimension() == Level.OVERWORLD;
        if (over && hour > 12100 && hour < 14200 && !home && !last.equals("camp") && level.canSeeSky(p.blockPosition()) && !level.isRaining() && camps(p, c) != null) {
            LAST.put(p.getUUID(), "camp");
            return ask(p, c, "idea.camp", 400, () -> camp(p, c), null);
        }
        if (!last.equals("cook") && raw(c) && c.wits.fire(level, p) != null) {
            LAST.put(p.getUUID(), "cook");
            return ask(p, c, "idea.cook", 300, () -> c.chores.begin(Chores.Task.COOK, c.blockPosition()), null);
        }
        if (!last.equals("wood") && !home && p.getInventory().countItem(net.minecraft.world.item.Items.OAK_LOG) == 0 && logs(p) < 8) {
            BlockPos tree = tree(level, c.blockPosition());
            if (tree != null && Parties.wild(level, tree)) {
                LAST.put(p.getUUID(), "wood");
                return ask(p, c, "idea.wood", 300, () -> c.chores.begin(Chores.Task.WOOD, tree), null);
            }
        }
        if (over && hour < 12000 && !last.equals("race") && !c.bond().traits().contains(Trait.LAZY) && p.getRandom().nextInt(3) > 0) {
            BlockPos goal = goal(p, c);
            if (goal != null) {
                LAST.put(p.getUUID(), "race");
                Eyes.ping(p, c.getId(), RoamNet.Sort.LEADER, -1, goal, 300);
                return ask(p, c, "idea.race", 320, () -> race(p, c, goal), () -> Quips.tell(c, "race.no"));
            }
        }
        if (!last.equals("trip")) {
            LAST.put(p.getUUID(), "trip");
            Component hint = Folks.around(p, c);
            if (hint != null && Quips.say(c, p, "idea.trip", 9000)) {
                Shows.after(60, () -> {
                    if (Shows.free(c)) dragonrealms.people.Said.tell(c, hint);
                });
                return true;
            }
        }
        LAST.put(p.getUUID(), "");
        return false;
    }

    private static boolean raw(Companion c) {
        int n = 0;
        for (int i = 0; i < c.bond().pack.getContainerSize(); i++) if (Care.raw(c.bond().pack.getItem(i))) n += c.bond().pack.getItem(i).getCount();
        return n >= 2;
    }

    private static int logs(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(net.minecraft.tags.ItemTags.LOGS)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    /** The foot of a tree that has grown by itself. */
    @Nullable
    private static BlockPos tree(ServerLevel level, BlockPos from) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-9, -2, -9), from.offset(9, 2, 9))) {
            if (!level.getBlockState(p).is(BlockTags.LOGS) || !Ground.earth(level.getBlockState(p.below())) || best != null && best.distSqr(from) <= p.distSqr(from)) continue;
            boolean leaves = false;
            for (int up = 3; up < 9 && !leaves; up++) for (BlockPos l : new BlockPos[]{p.above(up), p.above(up).north(), p.above(up).east()}) leaves |= level.getBlockState(l).getBlock() instanceof LeavesBlock && !level.getBlockState(l).getValue(LeavesBlock.PERSISTENT);
            if (leaves) best = p.immutable();
        }
        return best;
    }

    // ---- a race

    /** Open ground some way ahead to which there is a way on foot. */
    @Nullable
    static BlockPos goal(ServerPlayer p, Companion c) {
        ServerLevel level = p.level();
        for (int i = 0; i < 9; i++) {
            Vec3 way = Vec3.directionFromRotation(0, p.getYRot() + (p.getRandom().nextFloat() - 0.5F) * (40 + i * 34)).scale(28 + p.getRandom().nextInt(14));
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(p.position().add(way)));
            if (Math.abs(at.getY() - p.getY()) > 7 || !Ground.stands(level, at) || !level.getFluidState(at).isEmpty()) continue;
            Path path = c.getNavigation().createPath(at, 1);
            if (path != null && path.canReach()) return at;
        }
        return null;
    }

    static void race(ServerPlayer p, Companion c, BlockPos goal) {
        RACES.removeIf(r -> r.player == p || r.who == c);
        // now and then they win, now and then they do not
        double fast = Stride.RUN * (0.99 + c.getRandom().nextFloat() * 0.13 + (c.bond().traits().contains(Trait.BRAVE) ? 0.02 : 0));
        RACES.add(new Race(p, c, goal, fast));
        c.chores.stop();
        Eyes.ping(p, c.getId(), RoamNet.Sort.LEADER, -1, goal, 700);
    }

    static boolean racing(Companion c) {
        for (Race r : RACES) if (r.who == c) return true;
        return false;
    }

    static void tick() {
        for (Iterator<Race> it = RACES.iterator(); it.hasNext(); ) {
            Race r = it.next();
            r.t++;
            boolean off = r.who.isRemoved() || r.who.drive != null || dragonrealms.date.Dates.in(r.player) != null || r.who.battle.on() || r.who.down() || !r.player.isAlive() || r.player.hasDisconnected() || r.player.level() != r.who.level();
            double his = flat(r.player.position(), r.goal), mine = off ? 0 : flat(r.who.position(), r.goal);
            if (off || r.t > 700 || his > 110) {
                it.remove();
                if (!off) Quips.tell(r.who, "race.off");
                continue;
            }
            if (r.t < 0) {
                if (r.t % 20 == -1 || r.t == -61) r.player.sendOverlayMessage(Component.literal(String.valueOf(Math.max(1, (-r.t + 19) / 20))).withColor(0xFFD890));
                if (r.t % 20 == -1) r.player.level().playSound(null, r.player, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8F, 1);
                continue;
            }
            if (r.t == 0) {
                r.player.sendOverlayMessage(Component.translatable(Quips.KEY + "race.go").withColor(0xA8E8A0));
                r.player.level().playSound(null, r.player, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 1.5F);
                Quips.tell(r.who, "race.start");
            }
            if (his > 2.6 && mine > 2.6) {
                if (r.t % 60 == 40 && r.who.getRandom().nextInt(2) == 0) Quips.tell(r.who, mine < his ? "race.ahead" : "race.behind");
                continue;
            }
            it.remove();
            boolean won = his <= mine;
            r.player.sendOverlayMessage(Component.translatable(Quips.KEY + (won ? "race.you" : "race.me"), r.who.bond().shortName()).withColor(won ? 0xA8E8A0 : 0xE8D8A8));
            dragonheroes.Chimes.tell(r.player, won ? dragonheroes.Chimes.TRUST_UP : dragonheroes.Chimes.PAGE);
            Shows.play(r.who, won ? Shows.What.CHEER : Shows.What.HOP, 6, r.player, null);
            Companion who = r.who;
            Shows.after(12, () -> Quips.tell(who, won ? "race.lost" : "race.won"));
            dragonrealms.people.Minds.like(r.player, r.who.bond().id, 3, "race");
            r.who.bond().mark("race", r.who, "");
        }
        if (FIRES.isEmpty()) return;
        for (Fire f : List.copyOf(FIRES)) {
            if (f.level.getGameTime() % 40 != 0) continue;
            int hour = Folks.hour(f.level);
            ServerPlayer p = f.level.getServer().getPlayerList().getPlayer(f.player);
            boolean near = p != null && p.level() == f.level && f.at.distToCenterSqr(p.position()) < 40 * 40;
            if (near && (hour > 11000 && hour < 23800)) continue;
            if (near) for (Companion c : Band.near(p, 20)) if (Shows.free(c)) {
                Quips.tell(c, "camp.over");
                break;
            }
            out(f);
        }
    }

    private static double flat(Vec3 a, BlockPos b) {
        double x = a.x - b.getX() - 0.5, z = a.z - b.getZ() - 0.5;
        return Math.sqrt(x * x + z * z) + Math.max(0, Math.abs(a.y - b.getY()) - 3);
    }

    /** One tick of running for the one who takes part. @return whether the feet are taken */
    static boolean runs(Companion c) {
        for (Race r : RACES) {
            if (r.who != c) continue;
            if (r.t < 0) {
                // side by side at the start
                if (!c.stride.idle() && c.distanceToSqr(r.player) < 9) c.stride.stop();
                else if (c.distanceToSqr(r.player) > 9) c.stride.go(r.player.position(), Stride.WALK, 1);
                c.turn(Vec3.atCenterOf(r.goal), 20);
                return true;
            }
            c.stride.go(Vec3.atBottomCenterOf(r.goal), r.fast, 0);
            return true;
        }
        return false;
    }

    // ---- a fire for the night

    /** Where it could burn: on open ground before the player, in the wild. */
    @Nullable
    private static BlockPos camps(ServerPlayer p, Companion c) {
        ServerLevel level = p.level();
        if (FIRES.stream().anyMatch(f -> f.player.equals(p.getUUID())) || !Parties.wild(level, p.blockPosition())) return null;
        for (BlockPos at : Ground.around(level, p.blockPosition(), 4, 60)) {
            double far = at.distToCenterSqr(p.position());
            if (far < 5 || far > 20 || !level.canSeeSky(at) || !level.getBlockState(at).canBeReplaced() || !level.getBlockState(at.below()).isCollisionShapeFullBlock(level, at.below())) continue;
            boolean dry = true;
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 3, 1))) dry &= level.getBlockState(n).getCollisionShape(level, n).isEmpty() && !level.getBlockState(n).is(BlockTags.LEAVES);
            if (dry) return at.immutable();
        }
        return null;
    }

    static void camp(ServerPlayer p, Companion c) {
        BlockPos at = camps(p, c);
        if (at == null) {
            Quips.tell(c, "camp.none");
            return;
        }
        c.wits.attend(Ground.floor(p.level(), Vec3.atBottomCenterOf(at).add(c.position().subtract(Vec3.atBottomCenterOf(at)).horizontal().normalize().scale(1.4)), 1), c, 60);
        Shows.after(46, () -> light(p, c, at));
    }

    private static void light(ServerPlayer p, Companion c, BlockPos at) {
        ServerLevel level = p.level();
        if (c.isRemoved() || c.level() != level || !level.getBlockState(at).canBeReplaced()) return;
        BlockState was = level.getBlockState(at);
        Scramble.lend(level, at, was, Blocks.CAMPFIRE.defaultBlockState());
        FIRES.add(new Fire(level, at, p.getUUID()));
        c.turn(Vec3.atCenterOf(at), 180);
        c.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
        level.playSound(null, at, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
        Quips.tell(c, "camp.lit");
        c.bond().mark("camp", c, "");
        dragonrealms.people.Minds.like(p, c.bond().id, 2, "camp");
    }

    private static void out(Fire f) {
        FIRES.remove(f);
        Scramble.back(f.level, f.at);
        f.level.playSound(null, f.at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
    }
}
